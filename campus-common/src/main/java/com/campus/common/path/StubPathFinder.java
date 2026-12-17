package com.campus.common.path;

import com.campus.common.dto.MapData;
import com.campus.common.model.MapNode;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 临时实现：直接把起点和终点连成一条直线，距离按坐标估算。
 * 让 C、D 在 A 完成 Dijkstra 之前就能调用地图功能。A05 完成后不再使用。
 */
class StubPathFinder implements PathFinder {
    private final Map<Integer, MapNode> nodes;

    StubPathFinder(MapData map) {
        this.nodes = map.nodes().stream().collect(Collectors.toMap(MapNode::id, Function.identity()));
    }

    @Override
    public PathResult shortestPath(int from, int to) {
        MapNode a = nodes.get(from);
        MapNode b = nodes.get(to);
        if (a == null || b == null) {
            return PathResult.unreachable();
        }
        if (from == to) {
            return new PathResult(true, List.of(from), 0);
        }
        int distance = (int) Math.round(Math.hypot(a.x() - b.x(), a.y() - b.y()));
        return new PathResult(true, List.of(from, to), distance);
    }
}
