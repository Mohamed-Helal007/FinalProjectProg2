package com.hospital.scheduling;

import com.hospital.exception.InvalidStateTransitionException;

/** Every transition is illegal unless a concrete state overrides it. */
abstract class BaseAppointmentState implements AppointmentState {
    @Override public void checkIn(Appointment a) { reject("check in"); }
    @Override public void startConsultation(Appointment a) { reject("start consultation for"); }
    @Override public void complete(Appointment a) { reject("complete"); }
    @Override public void cancel(Appointment a) { reject("cancel"); }
    @Override public void markNoShow(Appointment a) { reject("mark as no-show"); }

    private void reject(String action) {
        throw new InvalidStateTransitionException("Cannot " + action + " a " + getStatus() + " appointment");
    }
}
