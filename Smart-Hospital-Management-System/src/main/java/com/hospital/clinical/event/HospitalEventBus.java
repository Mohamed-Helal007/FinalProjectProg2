package com.hospital.clinical.event;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HospitalEventBus {

    private final Map<Class<? extends HospitalEvent>,List<DomainEventListener<? extends HospitalEvent>>> listeners = new HashMap<>();
    public <E extends HospitalEvent> void subscribe(DomainEventListener<E> listener) {
        if (listener == null || listener.getEventType() == null) {
            throw new IllegalArgumentException("Listener and event type cannot be null");
        }
        listeners.computeIfAbsent(listener.getEventType(),key -> new ArrayList<>()).add(listener);
    }
    public void publish(HospitalEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }
        List<DomainEventListener<? extends HospitalEvent>>registeredListeners = listeners.get(event.getClass());
        if (registeredListeners == null) {
            return;
        }
        for (DomainEventListener<? extends HospitalEvent> listener: new ArrayList<>(registeredListeners)) {
            notifyListener(listener, event);
        }
    }
    private <E extends HospitalEvent> void notifyListener(DomainEventListener<E> listener,HospitalEvent event) {
        E typedEvent = listener.getEventType().cast(event);
        listener.onEvent(typedEvent);
    }
}