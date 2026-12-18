package com.campus.delivery.common.model;

import com.campus.delivery.common.enums.AccountStatus;
import com.campus.delivery.common.enums.Role;

import java.math.BigDecimal;

/**
 * 管理员账号。
 */
public class Admin extends User {

    public Admin() {
    }

    public Admin(long id, String username, String passwordHash, String salt,
                 AccountStatus status, BigDecimal balance) {
        super(id, username, passwordHash, salt, Role.ADMIN, status, balance);
    }
}
