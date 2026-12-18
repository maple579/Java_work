package com.campus.delivery.common.model;

import com.campus.delivery.common.enums.AccountStatus;
import com.campus.delivery.common.enums.Role;

import java.math.BigDecimal;

/**
 * 学生账号。
 */
public class Student extends User {

    public Student() {
    }

    public Student(long id, String username, String passwordHash, String salt,
                   AccountStatus status, BigDecimal balance) {
        super(id, username, passwordHash, salt, Role.STUDENT, status, balance);
    }
}
