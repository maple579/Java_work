package com.campus.common.dto;

/** 登录请求。密码明文传输（仅本机回环），服务端验证数据库中的密码摘要。 */
public record LoginReq(String username, String password) {
}
