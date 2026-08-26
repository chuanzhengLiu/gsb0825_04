package com.innflow.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class RevenueStats {
    private String startDate;
    private String endDate;
    private BigDecimal totalRevenue;
    private int totalBookings;
    private int totalRoomNights;
    private double occupancyRate;
    private List<ChannelRevenue> byChannel;
    private List<RoomTypeRevenue> byRoomType;
    private List<MonthlyRevenue> byMonth;

    @Data
    public static class ChannelRevenue {
        private String channel;
        private BigDecimal revenue;
        private int bookings;
    }

    @Data
    public static class RoomTypeRevenue {
        private Long roomTypeId;
        private String roomTypeName;
        private BigDecimal revenue;
        private int bookings;
        private int roomNights;
    }

    @Data
    public static class MonthlyRevenue {
        private String month;
        private BigDecimal revenue;
        private int bookings;
    }
}
