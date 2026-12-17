package com.campus.common.model;

import com.campus.common.dto.UserInfo;

import java.math.BigDecimal;

/**
 * 抽象用户类（课程知识点：超类与继承）。
 * 服务端从数据库读出用户后用 {@link #of} 创建对应子类；网络传输统一用 {@link UserInfo}。
 */
public abstract class User {
    protected final long id;
    protected final String username;
    protected final String displayName;
    protected final BigDecimal balance;

    protected User(long id, String username, String displayName, BigDecimal balance) {
        this.id = id;
        this.username = username;
        this.displayName = displayName;
        this.balance = balance == null ? BigDecimal.ZERO : balance;
    }

    public abstract Role getRole();

    /** 登录后首页标题，各角色不同。 */
    public abstract String homeTitle();

    public long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getDisplayName() {
        return displayName;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public UserInfo toInfo() {
        return new UserInfo(id, username, displayName, getRole(), balance);
    }

    public static User of(Role role, long id, String username, String displayName, BigDecimal balance) {
        return switch (role) {
            case STUDENT -> new Student(id, username, displayName, balance);
            case MERCHANT -> new Merchant(id, username, displayName, balance);
            case RIDER -> new Rider(id, username, displayName, balance);
            case ADMIN -> new Admin(id, username, displayName, balance);
        };
    }
}
