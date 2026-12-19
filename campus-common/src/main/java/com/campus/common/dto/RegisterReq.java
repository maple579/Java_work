package com.campus.common.dto;

import com.campus.common.model.Role;

/** 取餐点和店名仅对商家有效。 */
public record RegisterReq(String username, String password, String displayName, Role role,
                          String shopName, Integer pickupNodeId) {
}
