package com.campus.server.core;

import com.campus.common.protocol.ResultCode;

/**
 * 业务失败（余额不足、库存不足、状态不对等）。
 * 处理器里直接 throw，分发器会转成失败响应，message 原样显示给用户。
 * 在 Db.inTransaction 里抛出会让整个事务回滚。
 */
public class BizException extends RuntimeException {
    private final ResultCode code;

    public BizException(ResultCode code, String message) {
        super(message);
        this.code = code;
    }

    public ResultCode code() {
        return code;
    }
}
