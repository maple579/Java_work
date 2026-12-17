package com.campus.common.model;

/** 用户角色。数据库 users.role 存枚举名。 */
public enum Role {
    STUDENT("学生"),
    MERCHANT("商家"),
    RIDER("骑手"),
    ADMIN("管理员");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
