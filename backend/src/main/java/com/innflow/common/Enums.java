package com.innflow.common;

public final class Enums {

    private Enums() {}

    public enum RoomStatus {
        AVAILABLE,
        BOOKED,
        OCCUPIED,
        PENDING_CLEANING,
        MAINTENANCE
    }

    public enum BookingStatus {
        CONFIRMED,
        CHECKED_IN,
        CHECKED_OUT,
        CANCELLED
    }

    public enum Channel {
        MEITUAN,
        CTRIP,
        TUJIA,
        OFFLINE,
        OTHER
    }

    public enum CleaningTaskStatus {
        PENDING,
        ASSIGNED,
        IN_PROGRESS,
        COMPLETED
    }

    public enum ExceptionStatus {
        REPORTED,
        PROCESSING,
        RESOLVED
    }

    public enum MaintenanceType {
        PLUMBING,
        ELECTRICAL,
        FURNITURE,
        APPLIANCE,
        CLEANLINESS,
        OTHER
    }

    public enum WorkOrderStatus {
        PENDING,
        ASSIGNED,
        IN_PROGRESS,
        COMPLETED,
        CANCELLED
    }

    public enum WorkOrderPriority {
        LOW,
        MEDIUM,
        HIGH,
        URGENT
    }
}
