package com.campus.delivery.algorithm.path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 最短路径计算结果。
 */
public class PathResult {

    private final boolean reachable;
    private final double distance;
    private final List<Long> nodes;

    private PathResult(boolean reachable, double distance, List<Long> nodes) {
        this.reachable = reachable;
        this.distance = distance;
        this.nodes = nodes;
    }

    public static PathResult reachable(List<Long> nodes, double distance) {
        return new PathResult(true, distance, Collections.unmodifiableList(new ArrayList<>(nodes)));
    }

    public static PathResult unreachable() {
        return new PathResult(false, Double.POSITIVE_INFINITY, List.of());
    }

    public boolean isReachable() {
        return reachable;
    }

    public double getDistance() {
        return distance;
    }

    public List<Long> getNodes() {
        return nodes;
    }
}
