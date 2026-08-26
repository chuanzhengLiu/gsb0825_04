package com.innflow.dto;

import lombok.Data;
import java.util.List;

@Data
public class ConflictResponse {
    private boolean hasConflict;
    private String message;
    private List<ConflictDetail> conflicts;

    @Data
    public static class ConflictDetail {
        private Long bookingId;
        private String orderNo;
        private String roomNumber;
        private String roomName;
        private String channel;
        private String guestName;
        private String checkInDate;
        private String checkOutDate;
    }
}
