package com.campus.client.ui.map;

import com.campus.client.net.MockTransport;
import com.campus.common.dto.MapData;
import com.campus.common.model.MapEdge;
import com.campus.common.model.MapNode;
import com.campus.common.protocol.MessageType;

import java.util.List;

/** 地图假数据（负责人 A），与 sql/data.sql 中的地图一致。 */
public final class MapMock {
    public static final MapData MAP = new MapData(
            List.of(
                    new MapNode(1, "北门", 400, 40),
                    new MapNode(2, "第一食堂", 200, 150),
                    new MapNode(3, "图书馆", 400, 180),
                    new MapNode(4, "教学楼", 600, 150),
                    new MapNode(5, "体育馆", 650, 330),
                    new MapNode(6, "第二食堂", 180, 330),
                    new MapNode(7, "中心广场", 400, 320),
                    new MapNode(8, "宿舍1栋", 150, 500),
                    new MapNode(9, "宿舍2栋", 350, 520),
                    new MapNode(10, "宿舍3栋", 600, 500),
                    new MapNode(11, "南门", 400, 610),
                    new MapNode(12, "实验楼（施工中）", 730, 60)),
            List.of(
                    new MapEdge(1, 2, 260), new MapEdge(1, 3, 150), new MapEdge(1, 4, 260),
                    new MapEdge(2, 3, 210), new MapEdge(3, 4, 210), new MapEdge(2, 6, 190),
                    new MapEdge(3, 7, 140), new MapEdge(4, 5, 190), new MapEdge(6, 7, 220),
                    new MapEdge(7, 5, 250), new MapEdge(6, 8, 180), new MapEdge(7, 9, 210),
                    new MapEdge(5, 10, 180), new MapEdge(8, 9, 200), new MapEdge(9, 10, 250),
                    new MapEdge(9, 11, 100)));

    private MapMock() {
    }

    public static void install(MockTransport mock) {
        mock.on(MessageType.GET_MAP, req -> MAP);
    }
}
