package com.campus.delivery.server.dao;

import com.campus.delivery.common.model.MapEdge;
import com.campus.delivery.common.model.MapNode;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 地图 DAO 的 JDBC 实现。
 */
public class MapDaoJdbc implements MapDao {

    @Override
    public List<MapNode> listNodes(Connection connection) throws SQLException {
        List<MapNode> nodes = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, name, x, y FROM map_nodes ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MapNode node = new MapNode();
                node.setId(rs.getLong("id"));
                node.setName(rs.getString("name"));
                node.setX(rs.getDouble("x"));
                node.setY(rs.getDouble("y"));
                nodes.add(node);
            }
        }
        return nodes;
    }

    @Override
    public List<MapEdge> listEdges(Connection connection) throws SQLException {
        List<MapEdge> edges = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(
                "SELECT id, start_node_id, end_node_id, distance_meters FROM map_edges ORDER BY id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                MapEdge edge = new MapEdge();
                edge.setId(rs.getLong("id"));
                edge.setStartNodeId(rs.getLong("start_node_id"));
                edge.setEndNodeId(rs.getLong("end_node_id"));
                edge.setDistanceMeters(rs.getDouble("distance_meters"));
                edges.add(edge);
            }
        }
        return edges;
    }
}
