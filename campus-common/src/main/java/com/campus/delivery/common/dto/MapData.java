package com.campus.delivery.common.dto;

import com.campus.delivery.common.model.MapEdge;
import com.campus.delivery.common.model.MapNode;

import java.util.ArrayList;
import java.util.List;

/**
 * 校园地图数据。
 */
public class MapData {

    public List<MapNode> nodes = new ArrayList<>();
    public List<MapEdge> edges = new ArrayList<>();

    public MapData() {
    }

    public MapData(List<MapNode> nodes, List<MapEdge> edges) {
        this.nodes = nodes == null ? new ArrayList<>() : nodes;
        this.edges = edges == null ? new ArrayList<>() : edges;
    }
}
