package com.campus.client.ui.student;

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
        setTitle("余额充值");
        TextField amount = new TextField();
        amount.setPromptText("输入金额，最多两位小数");
        Label hint = new Label("仅增加虚拟余额，不会产生实际扣款。");
        hint.getStyleClass().add("muted-text");
        var pane = getDialogPane();
        pane.getStylesheets().addAll(owner.getScene().getStylesheets());
        pane.setContent(new VBox(10, new Label("充值金额（元）"), amount, hint));
        ButtonType confirm = new ButtonType("确认充值", ButtonBar.ButtonData.OK_DONE);
        pane.getButtonTypes().addAll(confirm, ButtonType.CANCEL);
        var button = pane.lookupButton(confirm);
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
