package com.campus.common.path;

import java.util.List;

/** 最短路径计算接口。DijkstraPathFinder 是具体实现。 */
public interface PathFinder {
    /** 节点不存在或无法到达时，返回不可达结果。 */
    PathResult shortestPath(int from, int to);

    /**
     * 路径计算结果。
     *
     * @param reachable 是否可达
     * @param nodeIds   从起点到终点依次经过的节点编号（含起点和终点）；不可达时为空
     * @param distance  总距离（米）；不可达时为 -1
     */
    public record PathResult(boolean reachable, List<Integer> nodeIds, int distance) {

        public static PathResult unreachable() {
            return new PathResult(false, List.of(), -1);
        }
    }
}
