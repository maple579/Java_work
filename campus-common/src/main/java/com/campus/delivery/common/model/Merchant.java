package com.campus.delivery.common.model;

import com.campus.delivery.common.enums.AccountStatus;
import com.campus.delivery.common.enums.Role;

import java.math.BigDecimal;

/**
 * 商家账号及其店铺资料。
 */
public class Merchant extends User {

    private long merchantId;
    private String shopName;
    private long pickupNodeId;
    private boolean open;

    public Merchant() {
    }

    public Merchant(long id, String username, String passwordHash, String salt,
                    AccountStatus status, BigDecimal balance,
                    long merchantId, String shopName, long pickupNodeId, boolean open) {
        super(id, username, passwordHash, salt, Role.MERCHANT, status, balance);
        this.merchantId = merchantId;
        this.shopName = shopName;
        this.pickupNodeId = pickupNodeId;
        this.open = open;
    }

    public long getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(long merchantId) {
        this.merchantId = merchantId;
    }

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
    }

    public long getPickupNodeId() {
        return pickupNodeId;
    }

    public void setPickupNodeId(long pickupNodeId) {
        this.pickupNodeId = pickupNodeId;
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }
}
