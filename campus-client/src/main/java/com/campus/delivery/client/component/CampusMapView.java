package com.campus.delivery.client.component;

import com.campus.delivery.common.dto.MapData;
import com.campus.delivery.common.dto.RouteResult;
import com.campus.delivery.common.model.MapEdge;
import com.campus.delivery.common.model.MapNode;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 可复用的校园地图组件：绘制节点/道路，按节点序列高亮最短路径。
 */
public class CampusMapView extends Region {

    private static final double LOGICAL_WIDTH = 900;
    private static final double LOGICAL_HEIGHT = 600;

    private final Canvas canvas = new Canvas();
    private MapData mapData;
    private RouteResult route;

    public CampusMapView() {
        getChildren().add(canvas);
        setMinWidth(320);
        setMinHeight(280);
    }

    public void setMapData(MapData mapData) {
        this.mapData = mapData;
        redraw();
    }

    public void setRoute(RouteResult route) {
        this.route = route;
        redraw();
    }

    @Override
    protected void layoutChildren() {
        double width = getWidth();
        double height = getHeight();
        if (width > 0 && height > 0) {
            canvas.setWidth(width);
            canvas.setHeight(height);
            redraw();
        }
    }

    private void redraw() {
        double width = canvas.getWidth();
        double height = canvas.getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        GraphicsContext gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.web("#eef3f9"));
        gc.fillRect(0, 0, width, height);

        if (mapData == null || mapData.nodes.isEmpty()) {
            gc.setFill(Color.web("#64748b"));
            gc.setFont(Font.font(14));
            gc.fillText("地图数据加载中...", 16, 28);
            return;
        }

        double scale = Math.min(width / LOGICAL_WIDTH, height / LOGICAL_HEIGHT);
        double offsetX = (width - LOGICAL_WIDTH * scale) / 2.0;
        double offsetY = (height - LOGICAL_HEIGHT * scale) / 2.0;

        Map<Long, MapNode> nodeMap = new HashMap<>();
        for (MapNode node : mapData.nodes) {
            nodeMap.put(node.getId(), node);
        }

        // 道路
        gc.setStroke(Color.web("#b9c6d8"));
        gc.setLineWidth(2.0);
        for (MapEdge edge : mapData.edges) {
            MapNode start = nodeMap.get(edge.getStartNodeId());
            MapNode end = nodeMap.get(edge.getEndNodeId());
            if (start == null || end == null) {
                continue;
            }
            gc.strokeLine(px(start.getX(), scale, offsetX), py(start.getY(), scale, offsetY),
                    px(end.getX(), scale, offsetX), py(end.getY(), scale, offsetY));
        }

        // 高亮路径
        if (route != null && route.reachable && route.nodeIds != null && route.nodeIds.size() >= 2) {
            gc.setStroke(Color.web("#f97316"));
            gc.setLineWidth(5.0);
            List<Long> ids = route.nodeIds;
            for (int i = 0; i < ids.size() - 1; i++) {
                MapNode start = nodeMap.get(ids.get(i));
                MapNode end = nodeMap.get(ids.get(i + 1));
                if (start == null || end == null) {
                    continue;
                }
                gc.strokeLine(px(start.getX(), scale, offsetX), py(start.getY(), scale, offsetY),
                        px(end.getX(), scale, offsetX), py(end.getY(), scale, offsetY));
            }
        }

        // 节点
        for (MapNode node : mapData.nodes) {
            double x = px(node.getX(), scale, offsetX);
            double y = py(node.getY(), scale, offsetY);
            boolean onRoute = route != null && route.reachable && route.nodeIds != null
                    && route.nodeIds.contains(node.getId());
            gc.setFill(onRoute ? Color.web("#f97316") : Color.web("#2f6f9f"));
            double radius = onRoute ? 8 : 6;
            gc.fillOval(x - radius, y - radius, radius * 2, radius * 2);
            gc.setFill(Color.web("#334155"));
            gc.setFont(Font.font(11));
            gc.fillText(node.getName(), x + 9, y - 8);
        }

        if (route != null && !route.reachable) {
            gc.setFill(Color.web("#b91c1c"));
            gc.setFont(Font.font(13));
            gc.fillText(route.message == null ? "无法到达目的地" : route.message, 16, 28);
        }
    }

    private double px(double x, double scale, double offsetX) {
        return offsetX + x * scale;
    }

    private double py(double y, double scale, double offsetY) {
        return offsetY + y * scale;
    }
}
