package com.campus.client.ui.map;

import com.campus.common.dto.MapData;
import com.campus.common.path.PathResult;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;

/**
 * 校园地图组件（负责人 A，任务 A06）。C、D 直接放进自己的页面：
 *
 * <pre>
 * Net.call(MessageType.GET_MAP, null, (MapData map) -&gt; {
 *     MapView view = new MapView(map);
 *     view.showPath(PathFinders.create(map).shortestPath(order.pickupNodeId(), order.destNodeId()));
 *     container.getChildren().setAll(view);
 * });
 * </pre>
 *
 * 要求：画出全部节点（名称）和道路（长度），showPath 高亮路径并显示总距离，不可达时显示提示。
 * 画布坐标范围 800 × 650。
 */
public class MapView extends StackPane {
    private final MapData map;
    private final Label info = new Label();

    public MapView(MapData map) {
        this.map = map;
        info.setText("地图组件待实现（A06），共 " + map.nodes().size() + " 个地点");
        getChildren().add(info);
        setPrefSize(800, 650);
    }

    public void showPath(PathResult path) {
        if (path == null || !path.reachable()) {
            info.setText("无法到达");
        } else {
            info.setText("路径 " + path.nodeIds() + "，共 " + path.distance() + " 米（地图组件待实现）");
        }
    }

    public void clearPath() {
        info.setText("共 " + map.nodes().size() + " 个地点");
    }
}
