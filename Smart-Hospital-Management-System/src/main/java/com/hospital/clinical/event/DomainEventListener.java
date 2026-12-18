package com.hospital.clinical.event;

public interface DomainEventListener<E extends HospitalEvent> {
    void onEvent (E event);
    Class<E> getEventType();

}
