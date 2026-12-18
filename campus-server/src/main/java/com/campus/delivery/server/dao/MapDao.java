package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.MapEdge;
import com.campus.delivery.common.model.MapNode;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

/**
 * 地图数据 DAO。
 */
public interface MapDao {

    List<MapNode> listNodes(Connection connection) throws SQLException;

    List<MapEdge> listEdges(Connection connection) throws SQLException;
}
