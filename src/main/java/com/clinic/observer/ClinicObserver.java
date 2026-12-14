package com.clinic.observer;

/**
 * Observer Pattern: implemented by UI views or listeners that refresh
 * whenever clinic data (patients, doctors, appointments, records) changes.
 */
public interface ClinicObserver {

    void onClinicDataChanged();
}

