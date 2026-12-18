package com.campus.delivery.algorithm.graph;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 邻接表图。节点以编号标识，边权为非负道路长度（米）。
 */
public class Graph {

    private final Map<Long, List<Edge>> adjacency = new HashMap<>();

    public void addNode(long id) {
        adjacency.computeIfAbsent(id, key -> new ArrayList<>());
    }

    public void addEdge(long from, long to, double weight) {
        if (weight < 0 || Double.isNaN(weight)) {
            throw new IllegalArgumentException("边权必须是非负数: " + weight);
        }
        addNode(from);
        addNode(to);
        adjacency.get(from).add(new Edge(to, weight));
    }

    public void addUndirectedEdge(long a, long b, double weight) {
        addEdge(a, b, weight);
        addEdge(b, a, weight);
    }

    public List<Edge> neighbors(long node) {
        return adjacency.getOrDefault(node, List.of());
    }

    public boolean containsNode(long node) {
        return adjacency.containsKey(node);
    }

    public Set<Long> nodeIds() {
        return Collections.unmodifiableSet(adjacency.keySet());
    }
}
