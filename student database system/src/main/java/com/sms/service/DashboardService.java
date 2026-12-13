package com.sms.service;

import com.sms.dao.DashboardDao;
import com.sms.model.DashboardStats;

/**
 * Service providing live statistics for the Dashboard view.
 */
public class DashboardService {
    private final DashboardDao dashboardDao;

    public DashboardService(DashboardDao dashboardDao) {
        this.dashboardDao = dashboardDao;
    }

    public DashboardStats getStats() {
        return dashboardDao.loadDashboardStats();
    }
}
