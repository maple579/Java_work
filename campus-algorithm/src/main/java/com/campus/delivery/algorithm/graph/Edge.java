package com.campus.delivery.algorithm.graph;

/**
 * 图的一条有向边。无向道路由两条反向边表示。
 */
public class Edge {

    private final long to;
    private final double weight;

    public Edge(long to, double weight) {
        this.to = to;
        this.weight = weight;
    }

    public long getTo() {
        return to;
    }

    public double getWeight() {
        return weight;
    }
}
