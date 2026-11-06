package org.coursework.client.ui.documents;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import org.coursework.client.document.DocumentInfo;
import org.coursework.client.document.Labels;
import org.coursework.client.document.TableData;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/** Вкладка «Документы»: таблица документов, кнопки операций и таблица с результатом. Решений не принимает. */
@SuppressWarnings("deprecation")      // CONSTRAINED_RESIZE_POLICY в JavaFX 21 помечена устаревшей, но работает
public class DocumentsView {
    private final Button uploadButton = new Button("Загрузить…");
    private final Button refreshButton = new Button("Обновить список");
    private final Button downloadButton = new Button("Скачать…");
    private final Button deleteButton = new Button("Удалить");
    private final Button classifyButton = new Button("Классифицировать");
    private final Button extractButton = new Button("Извлечь поля");
    private final Button duplicatesButton = new Button("Найти дубликаты");

    private final TableView<DocumentInfo> documentsTable = new TableView<>();
    private final Label resultTitle = new Label("Результат");
    private final TableView<List<String>> resultTable = new TableView<>();
    private final Label statusLabel = new Label();
    private final BorderPane root = new BorderPane();

    public DocumentsView() {
        FlowPane buttons = new FlowPane(8, 8, uploadButton, refreshButton, downloadButton, deleteButton,
                classifyButton, extractButton, duplicatesButton);
        buttons.setPadding(new Insets(12, 16, 8, 16));

        documentsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        documentsTable.getColumns().add(column("Файл", d -> d.filename().isEmpty() ? "—" : d.filename()));
        documentsTable.getColumns().add(column("Формат", DocumentInfo::format));
        documentsTable.getColumns().add(column("Тип документа", d -> Labels.value(d.docType())));
        documentsTable.getColumns().add(column("Статус", d -> Labels.value(d.status())));
        documentsTable.setPlaceholder(new Label("Документов пока нет. Нажмите «Загрузить…»"));

        resultTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        resultTable.setPlaceholder(new Label("Выберите документ и нажмите кнопку анализа"));
        VBox resultBox = new VBox(6, resultTitle, resultTable);
        resultBox.setPadding(new Insets(8, 16, 0, 16));
        VBox.setVgrow(resultTable, Priority.ALWAYS);

        VBox documentsBox = new VBox(6, new Label("Документы"), documentsTable);
        documentsBox.setPadding(new Insets(0, 16, 8, 16));
        VBox.setVgrow(documentsTable, Priority.ALWAYS);

        SplitPane split = new SplitPane(documentsBox, resultBox);
        split.setOrientation(javafx.geometry.Orientation.VERTICAL);
        split.setDividerPositions(0.5);

        statusLabel.setWrapText(true);
        statusLabel.setPadding(new Insets(6, 16, 10, 16));

        root.setTop(buttons);
        root.setCenter(split);
        root.setBottom(statusLabel);
    }

    private static TableColumn<DocumentInfo, String> column(String title, Function<DocumentInfo, String> value) {
        TableColumn<DocumentInfo, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    public Parent root() { return root; }

    // ----- выбор -----

    public Optional<DocumentInfo> selected() {
        return Optional.ofNullable(documentsTable.getSelectionModel().getSelectedItem());
    }

    public Optional<Path> chooseFileToUpload() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Выберите документ");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Документы", "*.pdf", "*.docx", "*.txt", "*.png", "*.jpg", "*.jpeg"));
        File file = chooser.showOpenDialog(root.getScene().getWindow());
        return Optional.ofNullable(file).map(File::toPath);
    }

    public Optional<Path> chooseSaveFile(String suggestedName) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Сохранить документ");
        chooser.setInitialFileName(suggestedName);
        File file = chooser.showSaveDialog(root.getScene().getWindow());
        return Optional.ofNullable(file).map(File::toPath);
    }

    public boolean confirmDelete(DocumentInfo document) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить документ «" + document + "»? Действие необратимо.", ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText(null);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    // ----- обработчики -----

    public void onUpload(Runnable h) { uploadButton.setOnAction(e -> h.run()); }
    public void onRefresh(Runnable h) { refreshButton.setOnAction(e -> h.run()); }
    public void onDownload(Runnable h) { downloadButton.setOnAction(e -> h.run()); }
    public void onDelete(Runnable h) { deleteButton.setOnAction(e -> h.run()); }
    public void onClassify(Runnable h) { classifyButton.setOnAction(e -> h.run()); }
    public void onExtract(Runnable h) { extractButton.setOnAction(e -> h.run()); }
    public void onFindDuplicates(Runnable h) { duplicatesButton.setOnAction(e -> h.run()); }

    // ----- отображение -----

    public void setDocuments(List<DocumentInfo> documents) { documentsTable.getItems().setAll(documents); }

    /** Показывает результат запроса таблицей; столбцы создаются по заголовкам из данных. */
    public void showTable(String title, TableData data) {
        resultTitle.setText(title);
        resultTable.getColumns().clear();
        for (int i = 0; i < data.columns().size(); i++) {
            int index = i;
            TableColumn<List<String>, String> column = new TableColumn<>(data.columns().get(i));
            column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    index < cell.getValue().size() ? cell.getValue().get(index) : ""));
            resultTable.getColumns().add(column);
        }
        resultTable.getItems().setAll(data.rows());
    }

    public void clearResult() {
        resultTitle.setText("Результат");
        resultTable.getColumns().clear();
        resultTable.getItems().clear();
    }

    public void setBusy(boolean busy) {
        uploadButton.setDisable(busy);
        refreshButton.setDisable(busy);
        downloadButton.setDisable(busy);
        deleteButton.setDisable(busy);
        classifyButton.setDisable(busy);
        extractButton.setDisable(busy);
        duplicatesButton.setDisable(busy);
    }

    public void showInfo(String message) { show(message, "-fx-text-fill: #2e7d32;"); }

    public void showError(String message) { show(message, "-fx-text-fill: #c62828;"); }

    private void show(String message, String style) {
        statusLabel.setStyle(style);
        statusLabel.setText(message);
    }
}
