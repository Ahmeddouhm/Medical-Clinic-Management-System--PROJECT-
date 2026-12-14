package com.clinic.observer;

import com.clinic.persistence.InMemoryClinicRepository;
import com.clinic.ui.ClinicAppController;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ObserverPatternTest {

    @Test
    void notifiesRegisteredObserversAndRespectsRemoval() {
        ClinicAppController controller = new ClinicAppController(new InMemoryClinicRepository(), false);
        int[] countA = {0};
        int[] countB = {0};

        ClinicObserver observerA = () -> countA[0]++;
        ClinicObserver observerB = () -> countB[0]++;

        controller.addObserver(observerA);
        controller.addObserver(observerA); // duplicate add ignored
        controller.addObserver(observerB);

        controller.notifyObservers();
        assertEquals(1, countA[0]);
        assertEquals(1, countB[0]);

        controller.removeObserver(observerB);
        controller.notifyObservers();
        assertEquals(2, countA[0]);
        assertEquals(1, countB[0]);
    }

    @Test
    void allowsObserverToUnregisterItselfDuringNotification() {
        ClinicAppController controller = new ClinicAppController(new InMemoryClinicRepository(), false);
        int[] calls = {0};
        ClinicObserver[] holder = new ClinicObserver[1];
        holder[0] = () -> {
            calls[0]++;
            controller.removeObserver(holder[0]);
        };

        controller.addObserver(holder[0]);
        controller.notifyObservers();
        controller.notifyObservers();
        assertEquals(1, calls[0]);
    }
}

