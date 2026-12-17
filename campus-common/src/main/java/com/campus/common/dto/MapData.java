package com.campus.common.dto;

import com.campus.common.model.MapEdge;
import com.campus.common.model.MapNode;

import java.util.List;

/** 整张校园地图。 */
public record MapData(List<MapNode> nodes, List<MapEdge> edges) {
}
