package com.sms.view.panels;

/**
 * Contract for main workspace panels that reload live data from SQLite when shown.
 */
public interface RefreshablePanel {
    void refreshData();
}
