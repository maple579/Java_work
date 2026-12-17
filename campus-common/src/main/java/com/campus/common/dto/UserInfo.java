package com.campus.common.dto;

import com.campus.common.model.Role;

import java.math.BigDecimal;

/** 网络上传输的用户信息（不含密码）。 */
public record UserInfo(long id, String username, String displayName, Role role, BigDecimal balance) {
}
