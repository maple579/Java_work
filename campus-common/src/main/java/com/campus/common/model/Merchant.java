package com.campus.common.model;

import java.math.BigDecimal;

/** 商家账号。店铺信息见 {@link Shop}，一个商家账号对应一个店铺。 */
public class Merchant extends User {
    public Merchant(long id, String username, String displayName, BigDecimal balance) {
        super(id, username, displayName, balance);
    }

    @Override
    public Role getRole() {
        return Role.MERCHANT;
    }

    @Override
    public String homeTitle() {
        return "校园外卖 · 商家端";
    }
}
