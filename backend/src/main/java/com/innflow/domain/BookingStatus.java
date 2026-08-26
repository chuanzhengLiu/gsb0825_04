package com.innflow.domain;

/** 订单状态 */
public enum BookingStatus {
    BOOKED,        // 已预订
    CHECKED_IN,    // 入住中
    CHECKED_OUT,   // 已退房
    CANCELLED      // 已取消
}
