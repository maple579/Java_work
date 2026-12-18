package com.campus.delivery.common.enums;

/**
 * 用户角色。角色由服务端根据登录账号确定。
 */
public enum Role {
    STUDENT("学生"),
    MERCHANT("商家"),
    RIDER("骑手"),
    ADMIN("管理员");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
