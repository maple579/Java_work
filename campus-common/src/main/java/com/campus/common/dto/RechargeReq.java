package com.campus.common.dto;

import java.math.BigDecimal;

/** 学生给自己的虚拟账户充值，账号由服务端从会话获取。 */
public record RechargeReq(BigDecimal amount) {
    public static final BigDecimal MAX_BALANCE = new BigDecimal("99999999.99");

    public boolean valid() {
        return amount != null && amount.signum() > 0 && amount.scale() <= 2
                && amount.compareTo(MAX_BALANCE) <= 0;
    }
}
