package com.campus.common.model;

import java.math.BigDecimal;

public class Rider extends User {
    public Rider(long id, String username, String displayName, BigDecimal balance) {
        super(id, username, displayName, balance);
    }

    @Override
    public Role getRole() {
        return Role.RIDER;
    }
}
