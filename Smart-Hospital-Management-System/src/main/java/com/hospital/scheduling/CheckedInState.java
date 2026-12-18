package com.hospital.scheduling;

class CheckedInState extends BaseAppointmentState {
    @Override public AppointmentStatus getStatus() { return AppointmentStatus.CHECKED_IN; }
    @Override public void startConsultation(Appointment a) { a.setState(new InProgressState()); }
    @Override public void cancel(Appointment a) { a.setState(new CancelledState()); }
    @Override public void markNoShow(Appointment a) { a.setState(new NoShowState()); }
}
