package com.innflow.dto;

import com.innflow.model.Booking;
import com.innflow.model.ChecklistRecord;
import com.innflow.model.CleaningTask;
import com.innflow.model.Guest;
import com.innflow.model.MaintenanceReport;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Mappers {

    private Mappers() {
    }

    public static Map<String, Object> toMap(Booking b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("roomId", b.getRoom().getId());
        m.put("roomName", b.getRoom().getName());
        m.put("roomType", b.getRoom().getType());
        m.put("channel", b.getChannel() == null ? null : b.getChannel().name());
        m.put("channelOrderNo", b.getChannelOrderNo());
        m.put("guestName", b.getGuestName());
        m.put("guestPhone", b.getGuestPhone());
        m.put("guestCount", b.getGuestCount());
        m.put("checkInDate", b.getCheckInDate());
        m.put("checkOutDate", b.getCheckOutDate());
        m.put("status", b.getStatus() == null ? null : b.getStatus().name());
        m.put("totalAmount", b.getTotalAmount());
        m.put("note", b.getNote());
        m.put("createdAt", b.getCreatedAt());
        return m;
    }

    public static Map<String, Object> toMap(CleaningTask t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("roomId", t.getRoom().getId());
        m.put("roomName", t.getRoom().getName());
        m.put("bookingId", t.getBooking() == null ? null : t.getBooking().getId());
        m.put("taskDate", t.getTaskDate());
        m.put("status", t.getStatus() == null ? null : t.getStatus().name());
        m.put("cleanerId", t.getCleaner() == null ? null : t.getCleaner().getId());
        m.put("cleanerName", t.getCleaner() == null ? null : t.getCleaner().getName());
        m.put("note", t.getNote());
        return m;
    }

    public static Map<String, Object> toMap(ChecklistRecord r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("taskId", r.getTask().getId());
        m.put("itemId", r.getItem().getId());
        m.put("content", r.getItem().getContent());
        m.put("sortOrder", r.getItem().getSortOrder());
        m.put("checked", r.isChecked());
        m.put("checkedAt", r.getCheckedAt());
        return m;
    }

    public static Map<String, Object> toMap(MaintenanceReport r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("roomId", r.getRoom().getId());
        m.put("roomName", r.getRoom().getName());
        m.put("taskId", r.getTask() == null ? null : r.getTask().getId());
        m.put("reporterName", r.getReporterName());
        m.put("description", r.getDescription());
        m.put("photoUrl", r.getPhotoUrl());
        m.put("status", r.getStatus() == null ? null : r.getStatus().name());
        m.put("createdAt", r.getCreatedAt());
        return m;
    }

    public static Map<String, Object> toMap(Guest g) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", g.getId());
        m.put("bookingId", g.getBooking().getId());
        m.put("channelOrderNo", g.getBooking().getChannelOrderNo());
        m.put("roomName", g.getBooking().getRoom().getName());
        m.put("name", g.getName());
        m.put("idCard", g.getIdCard());
        m.put("phone", g.getPhone());
        return m;
    }
}
