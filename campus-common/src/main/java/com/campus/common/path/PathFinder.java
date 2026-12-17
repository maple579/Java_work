package com.campus.common.path;

/** 最短路径计算接口。通过 {@link PathFinders#create} 获取实例。 */
public interface PathFinder {

    /**
     * @param from 起点节点编号
     * @param to   终点节点编号
     * @return 最短路径；节点不存在或不连通时返回 {@link PathResult#unreachable()}
     */
    PathResult shortestPath(int from, int to);
}
