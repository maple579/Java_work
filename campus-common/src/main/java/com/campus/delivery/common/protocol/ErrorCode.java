package com.campus.delivery.common.protocol;

/**
 * 协议错误码及默认提示。
 */
public enum ErrorCode {
    OK("成功"),
    AUTH_FAILED("用户名或密码错误"),
    ACCOUNT_DISABLED("账号已被禁用"),
    FORBIDDEN("无权限执行该操作"),
    INVALID_REQUEST("请求格式错误"),
    VALIDATION_FAILED("参数校验失败"),
    NOT_FOUND("数据不存在"),
    DUPLICATE("数据已存在"),
    INSUFFICIENT_BALANCE("余额不足"),
    INSUFFICIENT_STOCK("库存不足"),
    INVALID_STATE("当前状态不允许该操作"),
    ALREADY_CLAIMED("订单已被其他骑手抢走"),
    ALREADY_PROCESSED("请求已处理，请勿重复提交"),
    ROUTE_UNREACHABLE("无法到达目的地"),
    DB_ERROR("数据库操作失败"),
    INTERNAL_ERROR("服务器内部错误");

    private final String message;

    ErrorCode(String message) {
        this.message = message;
    }

    public String getMessage() {
        return message;
    }
}
