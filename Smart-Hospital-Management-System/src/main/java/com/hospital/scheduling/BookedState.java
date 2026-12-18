package com.hospital.scheduling;

class BookedState extends BaseAppointmentState {
    @Override public AppointmentStatus getStatus() { return AppointmentStatus.BOOKED; }
    @Override public void checkIn(Appointment a) { a.setState(new CheckedInState()); }
    @Override public void cancel(Appointment a) { a.setState(new CancelledState()); }
    @Override public void markNoShow(Appointment a) { a.setState(new NoShowState()); }
}
