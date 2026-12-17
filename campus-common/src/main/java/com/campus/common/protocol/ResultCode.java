package com.campus.common.protocol;

/** 响应结果码。除 OK 外都是失败，失败原因写在 Message.message 里给用户看。 */
public enum ResultCode {
    OK,
    BAD_REQUEST,
    NOT_LOGGED_IN,
    FORBIDDEN,
    NOT_FOUND,
    /** 订单当前状态不允许该操作，例如重复接单、重复退款。 */
    INVALID_STATE,
    INSUFFICIENT_BALANCE,
    OUT_OF_STOCK,
    /** 抢单失败：已被其他骑手抢走。 */
    ALREADY_CLAIMED,
    /** 服务端还没有人实现这个消息类型。 */
    NOT_IMPLEMENTED,
    /** 连接断开或服务器内部错误。 */
    ERROR
}
