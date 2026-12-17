package com.campus.common.model;

/** 地图道路（表 map_edges），双向通行，length 单位为米。 */
public record MapEdge(int from, int to, int length) {
}
