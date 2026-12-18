package com.hospital.scheduling;

class CompletedState extends BaseAppointmentState {
    @Override public AppointmentStatus getStatus() { return AppointmentStatus.COMPLETED; }
}
