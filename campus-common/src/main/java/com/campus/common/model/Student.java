package com.campus.common.model;

import java.math.BigDecimal;

public class Student extends User {
    public Student(long id, String username, String displayName, BigDecimal balance) {
        super(id, username, displayName, balance);
    }

    @Override
    public Role getRole() {
        return Role.STUDENT;
    }

    @Override
    public String homeTitle() {
        return "校园外卖 · 学生端";
    }
}
