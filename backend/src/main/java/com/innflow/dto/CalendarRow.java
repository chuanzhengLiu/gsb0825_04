package com.innflow.dto;

import java.util.List;

/** 日历上某一间房的整行（一段日期窗口内的每日房态）。 */
public class CalendarRow {
    private Long roomId;
    private String roomName;
    private String roomType;
    private List<CalendarCell> cells;

    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
    public String getRoomName() { return roomName; }
    public void setRoomName(String roomName) { this.roomName = roomName; }
    public String getRoomType() { return roomType; }
    public void setRoomType(String roomType) { this.roomType = roomType; }
    public List<CalendarCell> getCells() { return cells; }
    public void setCells(List<CalendarCell> cells) { this.cells = cells; }
}
