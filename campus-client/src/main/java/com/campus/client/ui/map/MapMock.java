package com.campus.client.ui.map;

import com.campus.client.net.MockTransport;
import com.campus.common.dto.MapData;
import com.campus.common.model.MapEdge;
import com.campus.common.model.MapNode;
import com.campus.common.protocol.MessageType;

import java.util.List;

/**
 * 珠海校区配送示意图，与 sql/data.sql 保持一致。
 * 参考中山大学校区图 https://www.sysu.edu.cn/xxg/zdxq.htm 和软件工程学院位置示意图。
 * 每个坐标单位约 2 米，另计道路绕行，取整到十米。12 号仅用于模拟封路。
 */
public final class MapMock {
    public static final MapData MAP = new MapData(
            List.of(
                    new MapNode(1, "北门", 711, 203),
                    new MapNode(2, "荔园食堂", 279, 284),
                    new MapNode(3, "图书馆", 318, 497),
                    new MapNode(4, "教学楼", 204, 398),
                    new MapNode(5, "多功能体育馆", 86, 524),
                    new MapNode(6, "榕园食堂", 559, 113),
                    new MapNode(7, "岁月湖餐厅", 501, 246),
                    new MapNode(8, "榕园宿舍区", 386, 78),
                    new MapNode(9, "荔园宿舍区", 222, 167),
                    new MapNode(10, "软件工程学院", 430, 361),
                    new MapNode(11, "南门", 524, 588),
                    new MapNode(12, "华厦门", 105, 83)),
            List.of(
                    new MapEdge(1, 6, 420), new MapEdge(1, 7, 510),
                    new MapEdge(2, 4, 330), new MapEdge(2, 7, 510),
                    new MapEdge(2, 9, 290), new MapEdge(2, 10, 410),
                    new MapEdge(3, 4, 320), new MapEdge(3, 5, 540),
                    new MapEdge(3, 11, 550), new MapEdge(4, 5, 420),
                    new MapEdge(4, 10, 530), new MapEdge(6, 7, 360),
                    new MapEdge(6, 8, 380), new MapEdge(7, 10, 300),
                    new MapEdge(8, 9, 490), new MapEdge(10, 11, 650)));

    private MapMock() {
    }

    public static void install(MockTransport mock) {
        mock.on(MessageType.GET_MAP, req -> MAP);
    }
}
