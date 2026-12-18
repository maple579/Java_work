package com.campus.delivery.server.service;

import com.campus.delivery.algorithm.graph.Graph;
import com.campus.delivery.algorithm.path.Dijkstra;
import com.campus.delivery.algorithm.path.PathResult;
import com.campus.delivery.common.dto.MapData;
import com.campus.delivery.common.dto.RouteResult;
import com.campus.delivery.common.model.MapEdge;
import com.campus.delivery.common.model.MapNode;
import com.campus.delivery.common.protocol.ErrorCode;
import com.campus.delivery.server.dao.MapDao;
import com.campus.delivery.server.dao.MapDaoJdbc;
import com.campus.delivery.server.db.Db;

/**
 * 地图加载与最短路计算，路径计算使用 campus-algorithm 模块。
 */
public class MapService {

    private final MapDao mapDao = new MapDaoJdbc();

    public MapData loadMap() {
        return Db.read(connection -> new MapData(mapDao.listNodes(connection), mapDao.listEdges(connection)));
    }

    public RouteResult findRoute(long from, long to) {
        MapData data = loadMap();
        Graph graph = new Graph();
        for (MapNode node : data.nodes) {
            graph.addNode(node.getId());
        }
        for (MapEdge edge : data.edges) {
            graph.addUndirectedEdge(edge.getStartNodeId(), edge.getEndNodeId(), edge.getDistanceMeters());
        }
        PathResult result = Dijkstra.shortestPath(graph, from, to);
        if (!result.isReachable()) {
            return RouteResult.unreachable(ErrorCode.ROUTE_UNREACHABLE.getMessage());
        }
        return RouteResult.reachable(result.getNodes(), result.getDistance());
    }
}
