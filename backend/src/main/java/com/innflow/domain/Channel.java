package com.innflow.domain;

/** 订单渠道 */
public enum Channel {
    MEITUAN("美团"),
    CTRIP("携程"),
    TUJIA("途家"),
    OFFLINE("线下");

    private final String label;
    Channel(String label) { this.label = label; }
    public String getLabel() { return label; }
}
