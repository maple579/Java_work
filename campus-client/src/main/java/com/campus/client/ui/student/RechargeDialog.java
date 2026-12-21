package com.campus.client.ui.student;

import javafx.scene.Node;
import javafx.scene.control.DialogPane;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.math.BigDecimal;

/** 仅用于课程演示的虚拟余额。 */
final class RechargeDialog extends Dialog<BigDecimal> {
    RechargeDialog(Window owner) {
        initOwner(owner);
        setTitle("虚拟余额充值");
        TextField amount = new TextField();
        amount.setPromptText("输入金额，最多两位小数");
        DialogPane pane = getDialogPane();
        pane.getStylesheets().addAll(owner.getScene().getStylesheets());
        pane.setContent(new VBox(10, new Label("充值金额（元）"), amount));
        ButtonType confirm = new ButtonType("确认充值", ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(confirm, ButtonType.CANCEL);
        Node button = pane.lookupButton(confirm);
        button.getStyleClass().add("primary-button");
        button.setDisable(true);
        amount.textProperty().addListener((obs, old, value) -> button.setDisable(!valid(value)));
        setResultConverter(choice -> choice == confirm ? new BigDecimal(amount.getText().strip()) : null);
        setOnShown(e -> amount.requestFocus());
    }

    private static boolean valid(String input) {
        String value = input.strip();
        return value.matches("[0-9]{1,8}(\\.[0-9]{1,2})?") && new BigDecimal(value).signum() > 0;
    }
}
