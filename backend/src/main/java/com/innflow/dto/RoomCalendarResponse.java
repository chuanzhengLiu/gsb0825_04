package com.innflow.dto;

import lombok.Data;
import java.util.List;

@Data
public class RoomCalendarResponse {
    private Long roomId;
    private String roomNumber;
    private String roomName;
    private Long roomTypeId;
    private String roomTypeName;
    private String floor;
    private List<DayStatus> days;

    @Data
    public static class DayStatus {
        private String date;
        private String status;
        private Long bookingId;
        private String orderNo;
        private String channel;
        private String guestName;
        private Long cleaningTaskId;
        private String cleaningStatus;
        private Long cleanerId;
        private String cleanerName;
        private boolean maintenance;
    }
}
