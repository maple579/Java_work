package com.campus.delivery.common.protocol;

/**
 * 请求类型与推送类型常量。
 */
public final class MessageTypes {

    private MessageTypes() {
    }

    public static final String PING = "PING";

    // 认证
    public static final String AUTH_LOGIN = "AUTH_LOGIN";
    public static final String AUTH_LOGOUT = "AUTH_LOGOUT";
    public static final String AUTH_ME = "AUTH_ME";

    // 学生（本工作区提供最小支撑，用于驱动 D 的完整订单流程）
    public static final String STUDENT_PRODUCT_LIST = "STUDENT_PRODUCT_LIST";
    public static final String STUDENT_ADDRESS_LIST = "STUDENT_ADDRESS_LIST";
    public static final String STUDENT_ORDER_CREATE = "STUDENT_ORDER_CREATE";
    public static final String STUDENT_ORDER_PAY = "STUDENT_ORDER_PAY";
    public static final String STUDENT_ORDER_CANCEL = "STUDENT_ORDER_CANCEL";
    public static final String STUDENT_ORDER_CONFIRM = "STUDENT_ORDER_CONFIRM";
    public static final String STUDENT_ORDER_LIST = "STUDENT_ORDER_LIST";

    // 商家（D01–D06）
    public static final String MERCHANT_SHOP_GET = "MERCHANT_SHOP_GET";
    public static final String MERCHANT_SHOP_UPDATE = "MERCHANT_SHOP_UPDATE";
    public static final String MERCHANT_CATEGORY_LIST = "MERCHANT_CATEGORY_LIST";
    public static final String MERCHANT_CATEGORY_SAVE = "MERCHANT_CATEGORY_SAVE";
    public static final String MERCHANT_CATEGORY_DELETE = "MERCHANT_CATEGORY_DELETE";
    public static final String MERCHANT_PRODUCT_LIST = "MERCHANT_PRODUCT_LIST";
    public static final String MERCHANT_PRODUCT_SAVE = "MERCHANT_PRODUCT_SAVE";
    public static final String MERCHANT_PRODUCT_DELETE = "MERCHANT_PRODUCT_DELETE";
    public static final String MERCHANT_PRODUCT_ON_SALE = "MERCHANT_PRODUCT_ON_SALE";
    public static final String MERCHANT_STOCK_UPDATE = "MERCHANT_STOCK_UPDATE";
    public static final String MERCHANT_ORDER_LIST = "MERCHANT_ORDER_LIST";
    public static final String MERCHANT_ORDER_ACCEPT = "MERCHANT_ORDER_ACCEPT";
    public static final String MERCHANT_ORDER_REJECT = "MERCHANT_ORDER_REJECT";
    public static final String MERCHANT_ORDER_PREPARE = "MERCHANT_ORDER_PREPARE";
    public static final String MERCHANT_STATS = "MERCHANT_STATS";

    // 骑手（D07–D11）
    public static final String RIDER_STATUS_UPDATE = "RIDER_STATUS_UPDATE";
    public static final String RIDER_AVAILABLE_ORDERS = "RIDER_AVAILABLE_ORDERS";
    public static final String RIDER_CURRENT_TASK = "RIDER_CURRENT_TASK";
    public static final String RIDER_ORDER_CLAIM = "RIDER_ORDER_CLAIM";
    public static final String RIDER_ORDER_PICKUP = "RIDER_ORDER_PICKUP";
    public static final String RIDER_ORDER_DELIVER = "RIDER_ORDER_DELIVER";
    public static final String RIDER_HISTORY = "RIDER_HISTORY";

    // 地图
    public static final String MAP_LOAD = "MAP_LOAD";

    // 服务端推送
    public static final String PUSH_ORDER_EVENT = "PUSH_ORDER_EVENT";
}
