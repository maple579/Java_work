package com.campus.delivery.common.enums;

/**
 * 账号状态。
 */
public enum AccountStatus {
    ENABLED("正常"),
    DISABLED("已禁用");

    private final String label;

    AccountStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
