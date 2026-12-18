package com.campus.delivery.algorithm.path;

import com.campus.delivery.algorithm.graph.Edge;
import com.campus.delivery.algorithm.graph.Graph;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * Dijkstra 最短路。无负权边；同点返回距离 0；不可达返回明确结果。
 */
public final class Dijkstra {

    private Dijkstra() {
    }

    public static PathResult shortestPath(Graph graph, long start, long end) {
        if (graph == null || !graph.containsNode(start) || !graph.containsNode(end)) {
            return PathResult.unreachable();
        }
        if (start == end) {
            return PathResult.reachable(java.util.List.of(start), 0.0);
        }

        Map<Long, Double> dist = new HashMap<>();
        Map<Long, Long> previous = new HashMap<>();
        PriorityQueue<NodeDistance> queue = new PriorityQueue<>(Comparator.comparingDouble(NodeDistance::distance));

        dist.put(start, 0.0);
        queue.add(new NodeDistance(start, 0.0));

        while (!queue.isEmpty()) {
            NodeDistance current = queue.poll();
            double known = dist.getOrDefault(current.node(), Double.POSITIVE_INFINITY);
            if (current.distance() > known) {
                continue;
            }
            if (current.node() == end) {
                break;
            }
            for (Edge edge : graph.neighbors(current.node())) {
                double nextDistance = current.distance() + edge.getWeight();
                if (nextDistance < dist.getOrDefault(edge.getTo(), Double.POSITIVE_INFINITY)) {
                    dist.put(edge.getTo(), nextDistance);
                    previous.put(edge.getTo(), current.node());
                    queue.add(new NodeDistance(edge.getTo(), nextDistance));
                }
            }
        }

        Double finalDistance = dist.get(end);
        if (finalDistance == null) {
            return PathResult.unreachable();
        }

        Deque<Long> path = new ArrayDeque<>();
        Long at = end;
        while (at != null) {
            path.addFirst(at);
            if (at == start) {
                break;
            }
            at = previous.get(at);
        }
        return PathResult.reachable(new java.util.ArrayList<>(path), finalDistance);
    }

    private record NodeDistance(long node, double distance) {
    }
}
