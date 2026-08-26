package com.innflow.dto;

import com.innflow.domain.Booking;

import java.util.List;

/**
 * 订单录入的冲突预检结果。
 * conflict=true 时列出所有与之重叠的既有订单，供前端提示。
 */
public class ConflictCheckResult {
    private boolean conflict;
    private List<Booking> conflictingBookings;

    public ConflictCheckResult(boolean conflict, List<Booking> conflictingBookings) {
        this.conflict = conflict;
        this.conflictingBookings = conflictingBookings;
    }

    public boolean isConflict() { return conflict; }
    public void setConflict(boolean conflict) { this.conflict = conflict; }
    public List<Booking> getConflictingBookings() { return conflictingBookings; }
    public void setConflictingBookings(List<Booking> conflictingBookings) { this.conflictingBookings = conflictingBookings; }
}
