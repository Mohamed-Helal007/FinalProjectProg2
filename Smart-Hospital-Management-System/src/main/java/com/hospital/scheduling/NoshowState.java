package com.hospital.scheduling;

class NoShowState extends BaseAppointmentState {
    @Override public AppointmentStatus getStatus() { return AppointmentStatus.NO_SHOW; }
}
