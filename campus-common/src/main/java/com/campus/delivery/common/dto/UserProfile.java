package com.campus.delivery.common.dto;

import com.campus.delivery.common.enums.Role;
import com.campus.delivery.common.model.Merchant;
import com.campus.delivery.common.model.Rider;
import com.campus.delivery.common.model.User;

import java.math.BigDecimal;

/**
 * 登录后返回给客户端的用户资料（不包含密码哈希和盐）。
 */
public class UserProfile {

    public long id;
    public String username;
    public Role role;
    public BigDecimal balance;
    public Long merchantId;
    public String shopName;
    public Long pickupNodeId;
    public Boolean open;
    public Long riderId;
    public Boolean online;

    public static UserProfile from(User user) {
        UserProfile profile = new UserProfile();
        profile.id = user.getId();
        profile.username = user.getUsername();
        profile.role = user.getRole();
        profile.balance = user.getBalance();
        if (user instanceof Merchant merchant) {
            profile.merchantId = merchant.getMerchantId();
            profile.shopName = merchant.getShopName();
            profile.pickupNodeId = merchant.getPickupNodeId();
            profile.open = merchant.isOpen();
        }
        if (user instanceof Rider rider) {
            profile.riderId = rider.getRiderId();
            profile.online = rider.isOnline();
        }
        return profile;
    }
}
