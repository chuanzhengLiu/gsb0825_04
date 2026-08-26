package com.innflow.dto;

import com.innflow.domain.RoomDayStatus;

import java.time.LocalDate;

/** 日历上某间房某天的房态单元格。 */
public class CalendarCell {
    private LocalDate date;
    private RoomDayStatus status;
    private Long bookingId;
    private String guestName;
    private String channelLabel;

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public RoomDayStatus getStatus() { return status; }
    public void setStatus(RoomDayStatus status) { this.status = status; }
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public String getGuestName() { return guestName; }
    public void setGuestName(String guestName) { this.guestName = guestName; }
    public String getChannelLabel() { return channelLabel; }
    public void setChannelLabel(String channelLabel) { this.channelLabel = channelLabel; }
}
