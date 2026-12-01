package com.clinic.singleton;

import com.clinic.factory.DoctorFactory;
import com.clinic.model.Appointment;
import com.clinic.model.AppointmentStatus;
import com.clinic.model.Doctor;
import com.clinic.model.DoctorSpecialization;
import com.clinic.model.Patient;
import com.clinic.persistence.InMemoryClinicRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class AppointmentSchedulingSystemTest {

    private InMemoryClinicRepository repository;
    private AppointmentSchedulingSystem scheduler;
    private Patient patient1;
    private Patient patient2;
    private Doctor cardiologist;
    private LocalDate nextMonday;

    @BeforeEach
    void setUp() {
        repository = new InMemoryClinicRepository();
        PatientDatabaseManager.getInstance().setRepository(repository);
        scheduler = AppointmentSchedulingSystem.getInstance();
        scheduler.setRepository(repository);

        patient1 = PatientDatabaseManager.getInstance().registerPatient(new Patient(
                null, "Salma Tarek", LocalDate.of(1995, 5, 10), "Female", "01011122233",
                "salma@test.com", "Cairo", "B+", "None"
        ));
        patient2 = PatientDatabaseManager.getInstance().registerPatient(new Patient(
                null, "Karim Nabil", LocalDate.of(1988, 8, 22), "Male", "01044455566",
                "karim@test.com", "Alexandria", "O-", "None"
        ));

        cardiologist = repository.saveDoctor(DoctorFactory.createDoctor(
                DoctorSpecialization.CARDIOLOGIST,
                null,
                "Dr. Hisham Zaki",
                "LIC-CARD-77",
                "01234567890",
                new BigDecimal("600.00"),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY),
                9,
                12,
                30
        ));

        nextMonday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    }

    @Test
    void getInstanceReturnsSameSingletonReference() {
        assertSame(AppointmentSchedulingSystem.getInstance(), AppointmentSchedulingSystem.getInstance());
    }

    @Test
    void computesAvailableSlotsAndExcludesNonWorkingDays() {
        List<LocalTime> mondaySlots = scheduler.getAvailableSlots(cardiologist.getId(), nextMonday);
        // 09:00 to 12:00 at 30 min intervals -> 6 slots
        assertEquals(6, mondaySlots.size());
        assertEquals(LocalTime.of(9, 0), mondaySlots.get(0));
        assertEquals(LocalTime.of(11, 30), mondaySlots.get(5));

        LocalDate tuesday = nextMonday.plusDays(1);
        assertTrue(scheduler.getAvailableSlots(cardiologist.getId(), tuesday).isEmpty());
    }

    @Test
    void booksSlotPreventsDoubleBookingAndAllowsRebookingAfterCancellation() {
        LocalTime slot = LocalTime.of(9, 30);
        Appointment booked = scheduler.bookAppointment(
                patient1.getId(), cardiologist.getId(), nextMonday, slot, "Chest checkup"
        );
        assertEquals(AppointmentStatus.SCHEDULED, booked.getStatus());

        assertThrows(IllegalStateException.class, () -> scheduler.bookAppointment(
                patient2.getId(), cardiologist.getId(), nextMonday, slot, "Duplicate attempt"
        ));

        scheduler.cancelAppointment(booked.getId());
        Appointment rebooked = scheduler.bookAppointment(
                patient2.getId(), cardiologist.getId(), nextMonday, slot, "Rebooked slot"
        );
        assertEquals(AppointmentStatus.SCHEDULED, rebooked.getStatus());
        assertEquals(patient2.getId(), rebooked.getPatientId());
    }

    @Test
    void enforcesValidStatusTransitionsAndRescheduling() {
        LocalTime slot1 = LocalTime.of(9, 0);
        LocalTime slot2 = LocalTime.of(9, 30);
        Appointment appt = scheduler.bookAppointment(
                patient1.getId(), cardiologist.getId(), nextMonday, slot1, "Initial check"
        );

        Appointment rescheduled = scheduler.rescheduleAppointment(appt.getId(), nextMonday, slot2);
        assertEquals(slot2, rescheduled.getTimeSlot());
        assertTrue(scheduler.getAvailableSlots(cardiologist.getId(), nextMonday).contains(slot1));

        scheduler.completeAppointment(appt.getId(), "Patient stable");
        assertEquals(AppointmentStatus.COMPLETED,
                scheduler.getAppointmentById(appt.getId()).orElseThrow().getStatus());

        assertThrows(IllegalStateException.class, () -> scheduler.cancelAppointment(appt.getId()));
        assertThrows(IllegalStateException.class, () -> scheduler.rescheduleAppointment(appt.getId(), nextMonday, slot1));

        Appointment second = scheduler.bookAppointment(
                patient2.getId(), cardiologist.getId(), nextMonday, slot1, "Follow-up"
        );
        scheduler.cancelAppointment(second.getId());
        assertThrows(IllegalStateException.class, () -> scheduler.completeAppointment(second.getId(), "Should fail"));
    }

    @Test
    void generateDailySlotsHandlesEndHour24WithoutDroppingFinalMidnightSlot() {
        Doctor lateDoctor = repository.saveDoctor(DoctorFactory.createDoctor(
                DoctorSpecialization.GENERAL_PRACTITIONER,
                null,
                "Dr. Night Shift",
                "LIC-GP-24",
                "01077788899",
                new BigDecimal("350.00"),
                Set.of(DayOfWeek.MONDAY),
                22,
                24,
                30
        ));

        List<LocalTime> slots = scheduler.generateDailySlots(lateDoctor, nextMonday);
        assertEquals(List.of(
                LocalTime.of(22, 0),
                LocalTime.of(22, 30),
                LocalTime.of(23, 0),
                LocalTime.of(23, 30)
        ), slots);
    }

    @Test
    void concurrentBookingsForSameSlotAllowOnlyOneWinner() throws Exception {
        int threads = 8;
        LocalTime contestedSlot = LocalTime.of(10, 0);
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger conflictCount = new AtomicInteger(0);

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    startGate.await();
                    try {
                        scheduler.bookAppointment(patient1.getId(), cardiologist.getId(), nextMonday, contestedSlot, "Race");
                        successCount.incrementAndGet();
                    } catch (IllegalStateException ex) {
                        conflictCount.incrementAndGet();
                    }
                    return null;
                }));
            }
            startGate.countDown();
            for (Future<?> f : futures) {
                f.get();
            }
        }
        assertEquals(1, successCount.get());
        assertEquals(threads - 1, conflictCount.get());
    }
}
