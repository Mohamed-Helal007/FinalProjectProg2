package com.hospital.scheduling;

class CancelledState extends BaseAppointmentState {
    @Override public AppointmentStatus getStatus() { return AppointmentStatus.CANCELLED; }
}
