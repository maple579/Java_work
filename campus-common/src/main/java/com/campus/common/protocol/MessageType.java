package com.campus.common.protocol;

import com.campus.common.dto.Requests.Empty;
import com.campus.common.dto.Requests.IdReq;
import com.campus.common.dto.Requests.LoginReq;
import com.campus.common.dto.MapData;
import com.campus.common.dto.Requests.PlaceOrderReq;
import com.campus.common.dto.Requests.RechargeReq;
import com.campus.common.dto.Requests.RegisterReq;
import com.campus.common.dto.Requests.SaveProductReq;
import com.campus.common.dto.UserInfo;
import com.campus.common.dto.MapData.MapNode;
import com.campus.common.model.Order;
import com.campus.common.model.Product;
import com.campus.common.model.Role;
import com.campus.common.model.Shop;

import java.lang.reflect.Type;
import java.util.EnumSet;
import java.util.Set;

import static com.campus.common.model.Role.MERCHANT;
import static com.campus.common.model.Role.RIDER;
import static com.campus.common.model.Role.STUDENT;

/** 每种消息的请求类型、响应类型及允许的角色。未指定角色的请求无需登录。 */
public enum MessageType {

    // ---------- B：账号 ----------
    /** 注册成功后仍需登录，不在网络上返回密码。 */
    REGISTER(RegisterReq.class, Empty.class),
    PICKUP_POINTS(Empty.class, Json.listOf(MapNode.class)),
    /** 登录，成功后服务端会话记住该用户。 */
    LOGIN(LoginReq.class, UserInfo.class),
    LOGOUT(Empty.class, Empty.class, STUDENT, MERCHANT, RIDER),
    /** 重新读取当前用户信息（余额会变）。 */
    MY_PROFILE(Empty.class, UserInfo.class, STUDENT, MERCHANT, RIDER),

    // ---------- A：地图 ----------
    /** 获取整张地图。路径由客户端用 PathFinder 在本地计算。 */
    GET_MAP(Empty.class, MapData.class, STUDENT, MERCHANT, RIDER),

    // ---------- C：学生 ----------
    LIST_SHOPS(Empty.class, Json.listOf(Shop.class), STUDENT),
    /** 请求 id = 店铺编号，只返回上架商品。 */
    LIST_PRODUCTS(IdReq.class, Json.listOf(Product.class), STUDENT),
    /** 下单并用余额支付：同一事务扣余额、扣库存、写订单。 */
    PLACE_ORDER(PlaceOrderReq.class, Order.class, STUDENT),
    RECHARGE(RechargeReq.class, UserInfo.class, STUDENT),
    MY_ORDERS(Empty.class, Json.listOf(Order.class), STUDENT),
    /** 请求 id = 订单编号。DELIVERED → COMPLETED。 */
    CONFIRM_RECEIPT(IdReq.class, Order.class, STUDENT),

    // ---------- D：商家 ----------
    /** 本店全部商品，包含已下架的。 */
    MY_SHOP_PRODUCTS(Empty.class, Json.listOf(Product.class), MERCHANT),
    SAVE_PRODUCT(SaveProductReq.class, Product.class, MERCHANT),
    SHOP_ORDERS(Empty.class, Json.listOf(Order.class), MERCHANT),
    /** WAITING_ACCEPT → COOKING */
    ACCEPT_ORDER(IdReq.class, Order.class, MERCHANT),
    /** WAITING_ACCEPT → REFUNDED，同一事务退余额、恢复库存。 */
    REJECT_ORDER(IdReq.class, Order.class, MERCHANT),
    /** COOKING → WAITING_DELIVERY */
    FINISH_COOKING(IdReq.class, Order.class, MERCHANT),

    // ---------- D：骑手 ----------
    /** 所有 WAITING_DELIVERY 且无人领取的订单。 */
    AVAILABLE_ORDERS(Empty.class, Json.listOf(Order.class), RIDER),
    /** WAITING_DELIVERY → DELIVERING，并发时只有一人成功，其余返回 ALREADY_CLAIMED。 */
    CLAIM_ORDER(IdReq.class, Order.class, RIDER),
    MY_DELIVERIES(Empty.class, Json.listOf(Order.class), RIDER),
    /** DELIVERING → DELIVERED，只有接单骑手本人可以操作。 */
    CONFIRM_DELIVERED(IdReq.class, Order.class, RIDER),

    // ---------- A：服务端推送（客户端用 Net.onPush 监听）----------
    /** 订单状态变化后推送给相关的学生、商家、骑手；变为待配送时推送给所有在线骑手。 */
    ORDER_UPDATED(null, Order.class);

    private final Type requestType;
    private final Type responseType;
    private final Set<Role> roles;

    MessageType(Type requestType, Type responseType, Role... roles) {
        this.requestType = requestType;
        this.responseType = responseType;
        this.roles = roles.length == 0 ? EnumSet.noneOf(Role.class) : EnumSet.of(roles[0], roles);
    }

    /** 请求 data 的类型；推送消息为 null。 */
    public Type requestType() {
        return requestType;
    }

    /** 响应（或推送）data 的类型。 */
    public Type responseType() {
        return responseType;
    }

    /** 允许调用的角色；为空表示无需登录。 */
    public Set<Role> roles() {
        return roles;
    }

    public boolean isPush() {
        return requestType == null;
    }

    public boolean isPublic() {
        return !isPush() && roles.isEmpty();
    }
}
