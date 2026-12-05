package org.coursework.client.ui.common;

import java.util.Locale;
import java.util.function.Function;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.shape.SVGPath;

public final class ReviewUi {
    private ReviewUi() {}

    public static final String SEARCH = "M 10,17 A 7,7 0 1,1 10,3 A 7,7 0 0,1 10,17 M 15,15 L 21,21";
    public static final String FILE = "M 6,2 H 14 L 20,8 V 22 H 6 Q 4,22 4,20 V 4 Q 4,2 6,2 M 14,2 V 8 H 20 M 8,13 H 16 M 8,17 H 15";
    public static final String EXTERNAL = "M 13,4 H 20 V 11 M 20,4 L 10,14 M 19,13 V 20 H 4 V 5 H 11";
    public static final String ALERT = "M 22,12 A 10,10 0 1,1 2,12 A 10,10 0 1,1 22,12 M 12,7 V 12 M 12,16 V 16.3";
    public static final String PLUS = "M 12,4 V 20 M 4,12 H 20";
    public static final String TRASH = "M 3,6 H 21 M 9,6 V 3 H 15 V 6 M 5,6 L 6,21 H 18 L 19,6 M 10,10 V 17 M 14,10 V 17";
    public static final String EYE = "M 2,12 Q 12,-3 22,12 Q 12,27 2,12 M 15,12 A 3,3 0 1,1 9,12 A 3,3 0 1,1 15,12";
    public static final String EYE_OFF = "M 3,3 L 21,21 M 7,6 Q 15,2 22,12 Q 20,15 18,16 M 14,18 Q 8,21 2,12 Q 4,9 5,8";

    public static Node icon(String path, int size, String color) {
        SVGPath glyph = new SVGPath();
        glyph.setContent(path);
        glyph.setFill(Color.TRANSPARENT);
        glyph.setStroke(Color.web(color));
        glyph.setStrokeWidth(1.7);
        glyph.setStrokeLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        glyph.setStrokeLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);
        double scale = size / 24.0;
        glyph.setScaleX(scale);
        glyph.setScaleY(scale);
        javafx.scene.layout.StackPane icon = new javafx.scene.layout.StackPane(glyph);
        icon.setMinSize(size, size);
        icon.setPrefSize(size, size);
        icon.setMaxSize(size, size);
        icon.setMouseTransparent(true);
        return icon;
    }

    public static Node fileIcon(String format, int size) {
        return icon(FILE, size, switch (format.toUpperCase(Locale.ROOT)) {
            case "PDF" -> "#B45353";
            case "DOC", "DOCX" -> "#4268A5";
            default -> "#78716C";
        });
    }

    public static Button button(String text, String kind) {
        Button button = new Button(text);
        button.getStyleClass().add(kind);
        return button;
    }

    public static Label label(String text, String... classes) {
        Label label = new Label(text);
        label.getStyleClass().addAll(classes);
        return label;
    }

    public static Label placeholder(String text) {
        Label result = label(text, "muted");
        result.setWrapText(true);
        result.setAlignment(Pos.CENTER);
        result.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);
        return result;
    }

    public static Label avatar(String name) {
        String initial = name == null || name.isBlank() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1));
        return label(initial.toUpperCase(Locale.ROOT), "avatar");
    }

    public static Label statusLabel(String text, String tone) {
        return label(text, "status-label", tone);
    }

    public static TextField search(String prompt) {
        TextField field = new TextField();
        field.setPromptText(prompt);
        field.setAccessibleText(prompt);
        field.getStyleClass().add("search-field");
        return field;
    }

    public static HBox searchBox(TextField field) {
        javafx.scene.layout.StackPane stack = new javafx.scene.layout.StackPane(field, icon(SEARCH, 16, "#78716C"));
        Node glyph = stack.getChildren().get(1);
        javafx.scene.layout.StackPane.setAlignment(glyph, Pos.CENTER_LEFT);
        javafx.scene.layout.StackPane.setMargin(glyph, new javafx.geometry.Insets(0, 0, 0, 11));
        HBox box = new HBox(stack);
        HBox.setHgrow(stack, Priority.ALWAYS);
        box.setPrefWidth(300);
        return box;
    }

    public static HBox row(Node... children) {
        HBox row = new HBox(8, children);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    public static Region spacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static <T> TableColumn<T, T> column(String title, double width, Function<T, Node> render) {
        TableColumn<T, T> column = new TableColumn<>(title.toUpperCase(Locale.ROOT));
        column.setPrefWidth(width);
        column.setReorderable(false);
        column.setSortable(false);
        column.setCellValueFactory(value -> new ReadOnlyObjectWrapper<>(value.getValue()));
        column.setCellFactory(ignored -> new TableCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty || item == null ? null : render.apply(item));
            }
        });
        return column;
    }

    public static void table(TableView<?> table, String empty) {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setFixedCellSize(36);
        table.setPlaceholder(placeholder(empty));
    }

    public static String display(String value) {
        return value == null || value.isBlank() ? "—" : value;
    }

    public static String date(String value) {
        return value != null && value.length() >= 10 ? value.substring(0, 10) : display(value);
    }

    public static String dateTime(String value) {
        return value != null && value.length() >= 16 ? value.substring(0, 16).replace('T', ' ') : display(value);
    }
}
