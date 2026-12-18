package com.hospital.scheduling;

class InProgressState extends BaseAppointmentState {
    @Override public AppointmentStatus getStatus() { return AppointmentStatus.IN_PROGRESS; }
    @Override public void complete(Appointment a) { a.setState(new CompletedState()); }
}
