package com.campus.common.model;

import java.math.BigDecimal;

public class Admin extends User {
    public Admin(long id, String username, String displayName, BigDecimal balance) {
        super(id, username, displayName, balance);
    }

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public String homeTitle() {
        return "校园外卖 · 管理员";
    }
}
