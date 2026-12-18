package com.campus.delivery.client.component;

import com.campus.delivery.client.util.UiUtil;
import com.campus.delivery.common.dto.ProductSaveRequest;
import com.campus.delivery.common.model.Category;
import com.campus.delivery.common.model.Product;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.StackPane;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import javafx.util.StringConverter;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 商品新增/编辑对话框（程序化布局），负责图片选择、预览和表单收集。
 */
public final class ProductEditDialog {

    private static final long MAX_IMAGE_BYTES = 2L * 1024 * 1024;

    private ProductEditDialog() {
    }

    public static ProductSaveRequest show(Window owner, Product existing, List<Category> categories) {
        Dialog<ButtonType> dialog = new Dialog<>();
        if (owner != null) {
            dialog.initOwner(owner);
        }
        dialog.setTitle(existing == null ? "新增商品" : "编辑商品");
        ButtonType saveType = new ButtonType("保存", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16));

        TextField nameField = new TextField(existing == null ? "" : existing.getName());
        nameField.setPrefWidth(260);
        TextField priceField = new TextField(existing == null ? "" : existing.getPrice().toPlainString());
        TextField stockField = new TextField(existing == null ? "0" : String.valueOf(existing.getStock()));
        TextArea descriptionArea = new TextArea(existing == null || existing.getDescription() == null ? "" : existing.getDescription());
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setPrefColumnCount(24);

        ComboBox<Category> categoryCombo = new ComboBox<>();
        categoryCombo.getItems().setAll(categories);
        categoryCombo.setPrefWidth(260);
        categoryCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Category category) {
                return category == null ? "" : category.getName();
            }

            @Override
            public Category fromString(String string) {
                return null;
            }
        });
        if (existing != null) {
            categories.stream()
                    .filter(category -> category.getId() == existing.getCategoryId())
                    .findFirst()
                    .ifPresent(categoryCombo::setValue);
        } else if (!categories.isEmpty()) {
            categoryCombo.getSelectionModel().selectFirst();
        }

        CheckBox onSaleCheckBox = new CheckBox("上架销售");
        onSaleCheckBox.setSelected(existing == null || existing.isOnSale());

        AtomicReference<String> imageBase64 = new AtomicReference<>();
        AtomicReference<String> imageFileName = new AtomicReference<>();
        ImageView imageView = new ImageView();
        imageView.setFitWidth(96);
        imageView.setFitHeight(96);
        imageView.setPreserveRatio(true);
        Label placeholder = new Label("暂无图片");
        StackPane preview = new StackPane(placeholder, imageView);
        preview.setPrefSize(100, 100);

        if (existing != null && existing.getImagePath() != null && !existing.getImagePath().isBlank()) {
            File current = new File(existing.getImagePath());
            if (current.isFile()) {
                imageView.setImage(new Image(current.toURI().toString(), 96, 96, true, true));
                placeholder.setVisible(false);
            }
        }

        Button chooseImage = new Button("选择图片");
        chooseImage.setOnAction(event -> {
            FileChooser chooser = new FileChooser();
            chooser.setTitle("选择商品图片");
            chooser.getExtensionFilters().add(
                    new FileChooser.ExtensionFilter("图片文件", "*.png", "*.jpg", "*.jpeg", "*.gif"));
            File file = chooser.showOpenDialog(owner);
            if (file == null) {
                return;
            }
            try {
                byte[] bytes = Files.readAllBytes(file.toPath());
                if (bytes.length > MAX_IMAGE_BYTES) {
                    UiUtil.showError("图片不能超过 2MB");
                    return;
                }
                imageBase64.set(Base64.getEncoder().encodeToString(bytes));
                imageFileName.set(file.getName());
                imageView.setImage(new Image(file.toURI().toString(), 96, 96, true, true));
                placeholder.setVisible(false);
            } catch (IOException e) {
                UiUtil.showError("读取图片失败：" + e.getMessage());
            }
        });

        int row = 0;
        grid.add(new Label("商品名称"), 0, row);
        grid.add(nameField, 1, row++, 2, 1);
        grid.add(new Label("分类"), 0, row);
        grid.add(categoryCombo, 1, row++, 2, 1);
        grid.add(new Label("价格（元）"), 0, row);
        grid.add(priceField, 1, row++, 2, 1);
        grid.add(new Label("库存"), 0, row);
        grid.add(stockField, 1, row++, 2, 1);
        grid.add(new Label("描述"), 0, row);
        grid.add(descriptionArea, 1, row++, 2, 1);
        grid.add(new Label("图片"), 0, row);
        grid.add(preview, 1, row);
        grid.add(chooseImage, 2, row++, 1, 1);
        grid.add(onSaleCheckBox, 1, row, 2, 1);

        dialog.getDialogPane().setContent(grid);

        Node saveButton = dialog.getDialogPane().lookupButton(saveType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String name = nameField.getText() == null ? "" : nameField.getText().trim();
            if (name.isEmpty()) {
                UiUtil.showError("商品名称不能为空");
                event.consume();
                return;
            }
            if (categoryCombo.getValue() == null) {
                UiUtil.showError("请选择商品分类");
                event.consume();
                return;
            }
            try {
                BigDecimal price = new BigDecimal(priceField.getText().trim());
                if (price.compareTo(BigDecimal.ZERO) <= 0) {
                    throw new NumberFormatException();
                }
                int stock = Integer.parseInt(stockField.getText().trim());
                if (stock < 0) {
                    throw new NumberFormatException();
                }
            } catch (RuntimeException e) {
                UiUtil.showError("价格必须大于 0，库存必须是非负整数");
                event.consume();
            }
        });

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != saveType) {
            return null;
        }

        ProductSaveRequest request = new ProductSaveRequest();
        request.id = existing == null ? null : existing.getId();
        request.categoryId = categoryCombo.getValue().getId();
        request.name = nameField.getText().trim();
        request.price = new BigDecimal(priceField.getText().trim());
        request.stock = Integer.parseInt(stockField.getText().trim());
        request.description = descriptionArea.getText();
        request.onSale = onSaleCheckBox.isSelected();
        request.imageBase64 = imageBase64.get();
        request.imageFileName = imageFileName.get();
        return request;
    }
}
