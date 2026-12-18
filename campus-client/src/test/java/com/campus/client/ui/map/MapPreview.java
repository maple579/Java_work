package com.campus.client.ui.map;

import com.campus.client.net.MockTransport;
import com.campus.client.net.Net;
import com.campus.common.dto.MapData;
import com.campus.common.model.MapNode;
import com.campus.common.path.PathFinder;
import com.campus.common.path.PathFinders;
import com.campus.common.protocol.MessageType;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;

/** 在 IDEA 运行 main，使用离线地图预览珠海校区的配送路线。 */
public class MapPreview {
    public static void main(String[] args) throws java.io.IOException {
        MockTransport mock = new MockTransport();
        MapMock.install(mock);
        Net.use(mock);
        Platform.startup(() -> Net.call(MessageType.GET_MAP, null, MapPreview::show));
    }

    private static void show(MapData map) {
        MapView view = new MapView(map);
        PathFinder finder = PathFinders.create(map);
        ComboBox<String> from = new ComboBox<>();
        ComboBox<String> to = new ComboBox<>();
        for (MapNode node : map.nodes()) {
            from.getItems().add(node.name());
            to.getItems().add(node.name());
        }
        from.setValue("榕园食堂");
        to.setValue("图书馆");
        Button show = new Button("查看路线");
        show.setOnAction(e -> {
            int start = map.nodes().get(from.getSelectionModel().getSelectedIndex()).id();
            int end = map.nodes().get(to.getSelectionModel().getSelectedIndex()).id();
            view.showPath(finder.shortestPath(start, end));
        });
        from.setOnAction(e -> show.fire());
        to.setOnAction(e -> show.fire());
        show.fire();

        Button clear = new Button("清除路线");
        clear.setOnAction(e -> view.clearPath());
        HBox controls = new HBox(10, new Label("起点"), from, new Label("终点"), to, show, clear);
        controls.setAlignment(Pos.CENTER);
        controls.setPadding(new Insets(12));
        BorderPane root = new BorderPane(view);
        root.setBottom(controls);
        Stage stage = new Stage();
        stage.setTitle("中山大学珠海校区 · 配送路线模拟");
        stage.setScene(new Scene(root, 810, 740));
        stage.show();
    }
}
