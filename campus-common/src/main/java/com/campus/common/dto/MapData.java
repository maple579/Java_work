package com.campus.common.dto;

import java.util.List;

/** 整张校园地图，包括地点和双向道路。 */
public record MapData(List<MapData.MapNode> nodes, List<MapData.MapEdge> edges) {

    /** 地图节点（表 map_nodes）。x、y 是画布坐标，画布大小 800 × 650。 */
    public record MapNode(int id, String name, double x, double y) {
    }

    /** 地图道路（表 map_edges），双向通行，length 单位为米。 */
    public record MapEdge(int from, int to, int length) {
    }
}
