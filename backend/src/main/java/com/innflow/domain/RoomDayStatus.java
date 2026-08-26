package com.innflow.domain;

/** 房态（日历上每间房每天的状态） */
public enum RoomDayStatus {
    FREE,          // 空闲
    BOOKED,        // 已订
    CHECKED_IN,    // 入住中
    TO_CLEAN,      // 待清洁
    MAINTENANCE    // 维护中
}
