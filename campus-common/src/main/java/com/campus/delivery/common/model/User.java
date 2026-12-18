package com.campus.delivery.common.model;

import com.campus.delivery.common.enums.AccountStatus;
import com.campus.delivery.common.enums.Role;

import java.math.BigDecimal;

/**
 * 抽象用户类：集中管理账号公共属性，角色子类扩展各自资料与行为。
 */
public abstract class User {

    private long id;
    private String username;
    private String passwordHash;
    private String salt;
    private Role role;
    private AccountStatus status;
    private BigDecimal balance;

    protected User() {
    }

    protected User(long id, String username, String passwordHash, String salt,
                   Role role, AccountStatus status, BigDecimal balance) {
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.salt = salt;
        this.role = role;
        this.status = status;
        this.balance = balance;
    }

    public boolean isEnabled() {
        return status == AccountStatus.ENABLED;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getSalt() {
        return salt;
    }

    public void setSalt(String salt) {
        this.salt = salt;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public void setStatus(AccountStatus status) {
        this.status = status;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }
}
