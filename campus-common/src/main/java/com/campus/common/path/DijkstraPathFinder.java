package com.campus.common.path;

import com.campus.common.dto.MapData;
import com.campus.common.dto.MapData.MapEdge;
import com.campus.common.dto.MapData.MapNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/** 道路长度以米为单位，地图坐标只用于绘图。 */
public class DijkstraPathFinder implements PathFinder {
    private record Step(int id, int distance) { }

    private final Map<Integer, List<Step>> graph = new HashMap<>();

    public DijkstraPathFinder(MapData map) {
        for (MapNode node : map.nodes()) {
            graph.put(node.id(), new ArrayList<>());
        }
        // 数据库里每条双向道路只存一次。
        for (MapEdge edge : map.edges()) {
            graph.get(edge.from()).add(new Step(edge.to(), edge.length()));
            graph.get(edge.to()).add(new Step(edge.from(), edge.length()));
        }
    }

    @Override
    public PathResult shortestPath(int from, int to) {
        if (!graph.containsKey(from) || !graph.containsKey(to)) {
            return PathResult.unreachable();
        }

        Map<Integer, Integer> dist = new HashMap<>();
        Map<Integer, Integer> parent = new HashMap<>();
        // dist 记录最短距离，parent 记录前驱。优先队列每次取距离最小的点。
        PriorityQueue<Step> queue = new PriorityQueue<>(
                (a, b) -> Integer.compare(a.distance(), b.distance()));
        dist.put(from, 0);
        queue.add(new Step(from, 0));

        while (!queue.isEmpty()) {
            Step current = queue.poll();
            int u = current.id();
            if (current.distance() != dist.get(u)) {
                continue; // 队列中保留的旧距离
            }
            if (u == to) break;

            for (Step edge : graph.get(u)) {
                int v = edge.id();
                int next = current.distance() + edge.distance();
                if (next < dist.getOrDefault(v, Integer.MAX_VALUE)) {
                    dist.put(v, next);
                    parent.put(v, u);
                    queue.add(new Step(v, next));
                }
            }
        }
        if (!dist.containsKey(to)) {
            return PathResult.unreachable();
        }

        // 从终点沿前驱回到起点，每次插在链表最前面。
        LinkedList<Integer> path = new LinkedList<>();
        int v = to;
        while (v != from) {
            path.addFirst(v);
            v = parent.get(v);
        }
        path.addFirst(from);
        return new PathResult(true, path, dist.get(to));
    }
}
