package com.hospital.ui;

/**
 * Simple contract implemented by every workspace page so navigation,
 * live event alerts, and the global Refresh action stay synchronized.
 */
public interface Refreshable {
    void refreshData();
}
