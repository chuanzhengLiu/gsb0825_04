package com.innflow.dto;

import java.math.BigDecimal;

/** 收入统计的一行聚合结果（按渠道/房型/月份分组）。 */
public class RevenueStat {
    private String dimension;   // 分组维度键，如 "美团" / "大床房" / "2026-08"
    private long orderCount;
    private long roomNights;    // 间夜数
    private BigDecimal revenue;

    public RevenueStat(String dimension, long orderCount, long roomNights, BigDecimal revenue) {
        this.dimension = dimension;
        this.orderCount = orderCount;
        this.roomNights = roomNights;
        this.revenue = revenue;
    }

    public String getDimension() { return dimension; }
    public void setDimension(String dimension) { this.dimension = dimension; }
    public long getOrderCount() { return orderCount; }
    public void setOrderCount(long orderCount) { this.orderCount = orderCount; }
    public long getRoomNights() { return roomNights; }
    public void setRoomNights(long roomNights) { this.roomNights = roomNights; }
    public BigDecimal getRevenue() { return revenue; }
    public void setRevenue(BigDecimal revenue) { this.revenue = revenue; }
}
