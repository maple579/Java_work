package com.campus.server.map;

import com.campus.common.dto.Empty;
import com.campus.common.dto.MapData;
import com.campus.common.model.MapEdge;
import com.campus.common.model.MapNode;
import com.campus.common.protocol.MessageType;
import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;
import com.campus.server.core.Session;
import com.campus.server.db.Db;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;

public class MapModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
        registry.register(MessageType.GET_MAP, (Session session, Empty req) ->
                Db.withConnection(MapModule::loadMap));
    }

    public static MapData loadMap(Connection conn) throws SQLException {
        var nodes = new ArrayList<MapNode>();
        var edges = new ArrayList<MapEdge>();
        try (var ps = conn.prepareStatement("SELECT id, name, x, y FROM map_nodes ORDER BY id");
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                nodes.add(new MapNode(rs.getInt("id"), rs.getString("name"),
                        rs.getDouble("x"), rs.getDouble("y")));
            }
        }
        try (var ps = conn.prepareStatement("SELECT from_node, to_node, length FROM map_edges ORDER BY id");
             var rs = ps.executeQuery()) {
            while (rs.next()) {
                edges.add(new MapEdge(rs.getInt("from_node"), rs.getInt("to_node"), rs.getInt("length")));
            }
        }
        return new MapData(nodes, edges);
    }
}
