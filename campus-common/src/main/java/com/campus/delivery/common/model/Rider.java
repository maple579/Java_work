package com.campus.delivery.common.model;

import com.campus.delivery.common.enums.AccountStatus;
import com.campus.delivery.common.enums.Role;

import java.math.BigDecimal;

/**
 * 骑手账号及在线状态。
 */
public class Rider extends User {

    private long riderId;
    private boolean online;

    public Rider() {
    }

    public Rider(long id, String username, String passwordHash, String salt,
                 AccountStatus status, BigDecimal balance,
                 long riderId, boolean online) {
        super(id, username, passwordHash, salt, Role.RIDER, status, balance);
        this.riderId = riderId;
        this.online = online;
    }

    public long getRiderId() {
        return riderId;
    }

    public void setRiderId(long riderId) {
        this.riderId = riderId;
    }

    public boolean isOnline() {
        return online;
    }

    public void setOnline(boolean online) {
        this.online = online;
    }
}
