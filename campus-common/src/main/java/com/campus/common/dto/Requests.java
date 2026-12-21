package com.campus.common.dto;

import com.campus.common.model.Role;

import java.math.BigDecimal;
import java.util.List;

/** 客户端请求的数据类型，统一放在这里。 */
public final class Requests {
    private Requests() {
    }

    /** 无参数的请求或无内容的响应。 */
    public record Empty() {
        public static final Empty INSTANCE = new Empty();
    }

    /** 只带一个编号的请求，例如订单号、店铺编号。 */
    public record IdReq(long id) {
    }

    /** 登录请求。密码明文传输（仅本机回环），服务端验证数据库中的密码摘要。 */
    public record LoginReq(String username, String password) {
    }

    /** 取餐点和店名仅对商家有效。 */
    public record RegisterReq(String username, String password, String displayName, Role role,
                              String shopName, Integer pickupNodeId) {
    }

    /** 购物车中的一行：商品和数量。 */
    public record CartLine(long productId, int quantity) {
    }

    /** 下单并支付。一个订单只包含同一店铺的商品。 */
    public record PlaceOrderReq(long shopId, int destNodeId, List<CartLine> lines) {
    }

    /** 学生给自己的虚拟账户充值，账号由服务端从会话获取。 */
    public record RechargeReq(BigDecimal amount) {
        public static final BigDecimal MAX_BALANCE = new BigDecimal("99999999.99");

        public boolean valid() {
            return amount != null && amount.signum() > 0 && amount.scale() <= 2
                    && amount.compareTo(MAX_BALANCE) <= 0;
        }
    }

    /**
     * 商家新增或修改商品。id 为 null 表示新增，否则修改。
     * 商品不删除，只通过 onSale 上下架，以免影响历史订单。
     */
    public record SaveProductReq(Long id, String name, BigDecimal price, int stock, boolean onSale) {
    }
}
