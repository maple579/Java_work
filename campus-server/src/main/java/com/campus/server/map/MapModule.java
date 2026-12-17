package com.campus.server.map;

import com.campus.server.core.HandlerModule;
import com.campus.server.core.HandlerRegistry;

/**
 * 地图（负责人 A）。
 * 待注册：GET_MAP —— 读取 map_nodes 和 map_edges，返回 MapData。
 */
public class MapModule implements HandlerModule {
    @Override
    public void register(HandlerRegistry registry) {
        // registry.register(MessageType.GET_MAP, (Session s, Empty req) -> ...);
    }
}
