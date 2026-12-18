package com.hospital.clinical.event;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class LowStockObserver implements DomainEventListener<LowStockEvent> {

    private final List<LowStockEvent> alerts =new ArrayList<>();

    @Override
    public void onEvent(LowStockEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }
        alerts.add(event);
        System.out.println(event.getSummary());
    }
    @Override
    public Class<LowStockEvent> getEventType() {
        return LowStockEvent.class;
    }
    public List<LowStockEvent> getAlerts() {
        return Collections.unmodifiableList(new ArrayList<>(alerts));
    }
}