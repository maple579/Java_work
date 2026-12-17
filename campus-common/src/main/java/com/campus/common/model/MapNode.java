package com.campus.common.model;

/** 地图节点（表 map_nodes）。x、y 是画布坐标，画布大小 800 × 650。 */
public record MapNode(int id, String name, double x, double y) {
}
