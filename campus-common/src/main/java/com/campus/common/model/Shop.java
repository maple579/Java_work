package com.campus.common.model;

/** 店铺（表 shops）。pickupNodeId 是取餐点的地图节点。 */
public record Shop(long id, long ownerId, String name, int pickupNodeId) {
}
