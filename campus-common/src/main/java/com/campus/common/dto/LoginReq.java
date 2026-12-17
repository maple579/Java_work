package com.campus.common.dto;

/** 登录请求。密码明文传输（仅本机回环），服务端做 SHA-256 后与数据库比对。 */
public record LoginReq(String username, String password) {
}
