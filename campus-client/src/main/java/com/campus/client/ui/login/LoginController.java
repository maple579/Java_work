package com.campus.client.ui.login;

import com.campus.client.Navigator;
import com.campus.client.net.Net;
import com.campus.common.dto.Requests.LoginReq;
import com.campus.common.dto.Requests.RegisterReq;
import com.campus.common.dto.MapData.MapNode;
import com.campus.common.model.Role;
import com.campus.common.protocol.MessageType;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;

import java.util.List;

public class LoginController {
    @FXML private VBox form, profile, merchant;
    @FXML private TextField usernameField, displayName, shopName;
    @FXML private PasswordField passwordField, confirm;
    @FXML private Label errorLabel;
    @FXML private Button submit, toggle;
    @FXML private ComboBox<String> role, pickup;

    private boolean registering;
    private List<MapNode> points = List.of();

    @FXML
    private void initialize() {
        errorLabel.managedProperty().bind(errorLabel.textProperty().isNotEmpty());
        for (Role r : Role.values()) {
            role.getItems().add(r.label());
        }
        role.getSelectionModel().selectFirst();
        role.setOnAction(e -> updateRole());
        profile.managedProperty().bind(profile.visibleProperty());
        merchant.managedProperty().bind(merchant.visibleProperty());
        confirm.managedProperty().bind(confirm.visibleProperty());
    }

    private Role selectedRole() {
        return Role.values()[role.getSelectionModel().getSelectedIndex()];
    }

    private void updateRole() {
        errorLabel.setText("");
        merchant.setVisible(selectedRole() == Role.MERCHANT);
        if (merchant.isVisible() && points.isEmpty()) {
            form.setDisable(true);
            Net.call(MessageType.PICKUP_POINTS, null, (List<MapNode> nodes) -> {
                form.setDisable(false);
                points = nodes;
                pickup.getItems().clear();
                for (MapNode node : nodes) {
                    pickup.getItems().add(node.name());
                }
                if (nodes.isEmpty()) errorLabel.setText("暂无取餐点，请先导入校园地图");
            }, this::failed);
        }
    }

    @FXML
    private void switchMode() {
        registering = !registering;
        profile.setVisible(registering);
        confirm.setVisible(registering);
        role.getSelectionModel().selectFirst();
        merchant.setVisible(false);
        displayName.clear();
        shopName.clear();
        pickup.getSelectionModel().clearSelection();
        passwordField.clear();
        confirm.clear();
        passwordField.setPromptText(registering ? "设置密码（8～128 个字符）" : "密码");
        errorLabel.setText("");
        submit.setText(registering ? "注册" : "登录");
        toggle.setText(registering ? "已有账号？返回登录" : "没有账号？立即注册");
    }

    @FXML
    private void onSubmit() {
        if (form.isDisabled()) return;
        String username = usernameField.getText().strip();
        String password = passwordField.getText();
        if (!registering) passwordField.setPromptText("密码");
        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("请输入账号和密码");
            return;
        }
        if (!registering) {
            form.setDisable(true);
            Net.call(MessageType.LOGIN, new LoginReq(username, password), Navigator::goHome, this::failed);
            return;
        }
        if (!password.equals(confirm.getText())) {
            errorLabel.setText("两次输入的密码不一致");
            return;
        }
        Role identity = selectedRole();
        String shop = null;
        Integer pickupId = null;
        if (identity == Role.MERCHANT) {
            shop = shopName.getText();
            int index = pickup.getSelectionModel().getSelectedIndex();
            if (index < 0) {
                errorLabel.setText("请选择取餐点");
                return;
            }
            pickupId = points.get(index).id();
        }
        RegisterReq req = new RegisterReq(username, password, displayName.getText(), identity, shop, pickupId);
        form.setDisable(true);
        Net.call(MessageType.REGISTER, req, ignored -> {
            form.setDisable(false);
            switchMode();
            usernameField.setText(username);
            passwordField.setPromptText("注册成功，请输入密码登录");
            passwordField.requestFocus();
        }, this::failed);
    }

    private void failed(String reason) {
        form.setDisable(false);
        errorLabel.setText(reason);
    }
}
