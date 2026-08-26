package com.innflow.dto;

import lombok.Data;

@Data
public class DashboardStats {
    private int totalRooms;
    private int availableRooms;
    private int occupiedRooms;
    private int pendingCleaningRooms;
    private int maintenanceRooms;
    private int todayBookings;
    private int todayCheckIns;
    private int todayCheckOuts;
    private int pendingCleaningTasks;
    private int unassignedCleaningTasks;
    private int openExceptions;
    private int pendingWorkOrders;
}
