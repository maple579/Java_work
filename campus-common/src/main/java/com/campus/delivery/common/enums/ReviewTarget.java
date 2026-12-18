package com.campus.delivery.common.enums;

/**
 * 评价对象。
 */
public enum ReviewTarget {
    MERCHANT("商家"),
    RIDER("骑手");

    private final String label;

    ReviewTarget(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
