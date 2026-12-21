package com.campus.client.ui.map;

import com.campus.common.dto.MapData;
import com.campus.common.dto.MapData.MapEdge;
import com.campus.common.dto.MapData.MapNode;
import com.campus.common.model.Order;
import com.campus.common.path.DijkstraPathFinder;
import com.campus.common.path.PathFinder.PathResult;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.stage.Stage;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 学生和骑手共用的订单配送地图。 */
public class MapView extends StackPane {
    private static final Color ROUTE = Color.web("#d29b00");
    private static final Color ROUTE_TEXT = Color.web("#805a00");
    private static final Color INK = Color.web("#203950");
    private final Canvas canvas = new Canvas();
    private final Label info = new Label();
    private final Map<Integer, MapNode> nodes = new HashMap<>();
    private final List<MapEdge> roads;
    private List<Integer> path = List.of();

    private MapView(MapData map) {
        for (MapNode node : map.nodes()) {
            nodes.put(node.id(), node);
        }
        roads = map.edges();
        setPrefSize(800, 690);
        canvas.setManaged(false);
        info.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, 16));
        setAlignment(info, Pos.TOP_CENTER);
        getChildren().addAll(canvas, info);
    }

    /** 学生和骑手用同一窗口查看订单路线。 */
    public static void showRoute(Scene owner, MapData map, Order order) {
        MapView view = new MapView(map);
        view.showPath(new DijkstraPathFinder(map).shortestPath(order.pickupNodeId(), order.destNodeId()));
        Stage window = new Stage();
        window.initOwner(owner.getWindow());
        window.setTitle(order.shopName() + " → " + order.destNodeName());
        Scene scene = new Scene(view, 820, 660);
        scene.getStylesheets().addAll(owner.getStylesheets());
        window.setScene(scene);
        window.show();
    }

    private void showPath(PathResult result) {
        info.getStyleClass().removeAll("route-info", "error-text");
        if (result == null || !result.reachable()) {
            path = List.of();
            info.setText("模拟路网无法到达，请选择其他地点");
            info.getStyleClass().add("error-text");
        } else {
            path = result.nodeIds();
            info.setText(nodes.get(path.getFirst()).name() + " → " + nodes.get(path.getLast()).name()
                    + "      约 " + result.distance() + " 米");
            info.getStyleClass().add("route-info");
        }
        requestLayout();
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        // 保持原图的 800 × 650 比例，给顶部的路线说明留出空间。
        double scale = Math.min(getWidth() / 800, (getHeight() - 36) / 650);
        if (scale <= 0) {
            return;
        }
        canvas.setWidth(800 * scale);
        canvas.setHeight(650 * scale);
        canvas.relocate((getWidth() - canvas.getWidth()) / 2, 36);
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.setTransform(scale, 0, 0, scale, 0, 0);
        g.clearRect(0, 0, 800, 650);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setTextAlign(TextAlignment.CENTER);
        drawCampus(g);

        for (MapEdge road : roads) {
            drawRoad(g, road.from(), road.to(), Color.web("#c9bfa6"), 5);
        }
        for (int i = 1; i < path.size(); i++) {
            drawRoad(g, path.get(i - 1), path.get(i), ROUTE, 9);
        }
        for (MapEdge road : roads) {
            MapNode a = nodes.get(road.from());
            MapNode b = nodes.get(road.to());
            // 荔园到软院的距离标签稍向荔园移动，避开学院名称。
            double t = a.id() == 2 && b.id() == 10 ? 0.39 : 0.5;
            badge(g, String.valueOf(road.length()), a.x() + (b.x() - a.x()) * t,
                    a.y() + (b.y() - a.y()) * t, 48, 16, INK);
        }
        for (MapNode node : nodes.values()) {
            drawNode(g, node);
        }
    }

    // 山地、海岸和湖面只作方位提示，不参与最短路计算。
    private void drawCampus(GraphicsContext g) {
        g.setFill(Color.web("#fcf8e8"));
        g.fillRect(0, 0, 800, 650);
        g.setFill(Color.web("#f4e5ad"));
        g.beginPath();
        g.moveTo(0, 0);
        g.lineTo(345, 0);
        g.bezierCurveTo(300, 110, 130, 60, 148, 245);
        g.bezierCurveTo(160, 345, 62, 350, 0, 470);
        g.fill();
        g.setFill(Color.web("#d5edf4"));
        g.beginPath();
        g.moveTo(800, 130);
        g.bezierCurveTo(752, 306, 626, 386, 562, 650);
        g.lineTo(800, 650);
        g.fill();
        g.fillOval(528, 274, 102, 57);
        g.setFont(Font.font("Microsoft YaHei", 16));
        g.setFill(Color.web("#33748d"));
        g.fillText("岁月湖", 579, 308);
        g.fillText("唐家湾", 711, 515);
        g.setFill(INK);
        g.fillText("↑ 北", 745, 40);
        g.fillText("距离（米）", 80, 628);
    }

    private void drawRoad(GraphicsContext g, int from, int to, Color color, int width) {
        MapNode a = nodes.get(from);
        MapNode b = nodes.get(to);
        g.setStroke(color);
        g.setLineWidth(width);
        g.strokeLine(a.x(), a.y(), b.x(), b.y());
    }

    private void drawNode(GraphicsContext g, MapNode node) {
        Color color = path.contains(node.id()) ? ROUTE : INK;
        if (path.size() > 1 && node.id() == path.getLast()) {
            color = Color.web("#c45127");
        }
        g.setFill(Color.WHITE);
        g.fillOval(node.x() - 12, node.y() - 12, 24, 24);
        g.setFill(color);
        g.fillOval(node.x() - 9, node.y() - 9, 18, 18);
        double width = node.name().length() * 18 + 16;
        double x = Math.clamp(node.x(), width / 2 + 4, 796 - width / 2);
        badge(g, node.name(), x, node.y() - 26, width, 18, color.equals(ROUTE) ? ROUTE_TEXT : color);
    }

    private void badge(GraphicsContext g, String text, double x, double y, double width, int size, Color color) {
        g.setFill(Color.WHITE);
        g.fillRoundRect(x - width / 2, y - 12, width, 24, 10, 10);
        g.setFill(color);
        g.setFont(Font.font("Microsoft YaHei", FontWeight.BOLD, size));
        g.fillText(text, x, y + 6);
    }
}
