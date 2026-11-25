package org.coursework.client.ui.documents;

import java.io.File;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import org.coursework.client.document.DocumentInfo;
import org.coursework.client.document.TableData;
import org.coursework.client.ui.StatusLabel;

/**
 * Вкладка «Документы»: список, кнопки операций, чекбокс OCR, таблица результата анализа
 * и отдельное поле с текстом документа. Решений не принимает.
 */
@SuppressWarnings("deprecation")      // CONSTRAINED_RESIZE_POLICY в JavaFX 21 помечена устаревшей, но работает
public class DocumentsView {

    private static final String RESULT_TITLE = "Результат анализа";
    private static final String TEXT_TITLE = "Текст документа";

    private final Button uploadButton = new Button("Загрузить…");
    private final Button refreshButton = new Button("Обновить");
    private final Button downloadButton = new Button("Скачать…");
    private final Button deleteButton = new Button("Удалить");
    private final CheckBox ocrCheckBox = new CheckBox("Распознавать через OCR");
    private final Button classifyButton = new Button("Классифицировать");
    private final Button extractButton = new Button("Извлечь поля");
    private final Button textButton = new Button("Показать текст");
    private final Button duplicatesButton = new Button("Найти дубликаты");
    private final Button summarizeButton = new Button("Суммаризация");
    private final Button createReportButton = new Button("Создать отчёт (PDF)…");
    private final Button reportsButton = new Button("Мои отчёты");
    private final Button downloadReportButton = new Button("Скачать отчёт…");

    private final TableView<DocumentInfo> documentsTable = new TableView<>();
    private final Label resultTitle = new Label(RESULT_TITLE);
    private final TableView<List<String>> resultTable = new TableView<>();
    private final Label textTitle = new Label(TEXT_TITLE);
    private final TextArea textArea = new TextArea();

    private final StatusLabel statusLabel = new StatusLabel();
    private boolean busy;
    private boolean waiting;
    private final ProgressBar progress = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
    private final BorderPane root = new BorderPane();

    public DocumentsView() {
        ocrCheckBox.setTooltip(new Tooltip("Для PDF-сканов без текстового слоя. Работает медленнее обычного чтения."));

        FlowPane fileButtons = new FlowPane(8, 8, uploadButton, downloadButton, deleteButton, refreshButton);
        FlowPane analysisButtons = new FlowPane(8, 8, ocrCheckBox, classifyButton, extractButton, textButton, duplicatesButton, summarizeButton);
        analysisButtons.setAlignment(Pos.CENTER_LEFT);
        FlowPane reportButtons = new FlowPane(8, 8, createReportButton, reportsButton, downloadReportButton);
        VBox toolbar = new VBox(8, fileButtons, analysisButtons, reportButtons);
        toolbar.setPadding(new Insets(12, 16, 8, 16));

        documentsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        documentsTable.getColumns().add(column("Файл", d -> d.filename().isEmpty() ? "—" : d.filename()));
        documentsTable.getColumns().add(column("Формат", DocumentInfo::format));
        documentsTable.getColumns().add(column("Размер", DocumentInfo::sizeText));
        documentsTable.setPlaceholder(new Label("Документов пока нет. Нажмите «Загрузить…»"));

        resultTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        resultTable.setPlaceholder(new Label("Выберите документ и нажмите кнопку анализа"));
        VBox resultBox = section(resultTitle, resultTable);

        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPromptText("Выберите документ и нажмите «Показать текст»");
        VBox textBox = section(textTitle, textArea);

        SplitPane details = new SplitPane(resultBox, textBox);
        details.setDividerPositions(0.4);

        VBox documentsBox = section(new Label("Документы"), documentsTable);
        SplitPane split = new SplitPane(documentsBox, details);
        split.setOrientation(Orientation.VERTICAL);
        split.setDividerPositions(0.38);

        progress.setPrefWidth(110);
        progress.setVisible(false);
        HBox.setHgrow(statusLabel, Priority.ALWAYS);
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        HBox bottom = new HBox(12, statusLabel, progress);
        bottom.setAlignment(Pos.CENTER_LEFT);
        bottom.setPadding(new Insets(6, 16, 10, 16));

        root.setTop(new VBox(toolbar, new Separator()));
        root.setCenter(split);
        root.setBottom(bottom);
    }

    private static VBox section(Label title, javafx.scene.Node content) {
        title.setStyle("-fx-font-weight: bold;");
        VBox box = new VBox(6, title, content);
        box.setPadding(new Insets(8, 16, 8, 16));
        VBox.setVgrow(content, Priority.ALWAYS);
        return box;
    }

    private static TableColumn<DocumentInfo, String> column(String title, Function<DocumentInfo, String> value) {
        TableColumn<DocumentInfo, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    public Parent root() { return root; }

    // ----- выбор и ввод -----

    public Optional<DocumentInfo> selected() {
        return Optional.ofNullable(documentsTable.getSelectionModel().getSelectedItem());
    }

    public boolean ocrRequired() { return ocrCheckBox.isSelected(); }

    /** OCR есть только у PDF: для остальных форматов чекбокс блокируется и снимается. */
    public void setOcrAvailable(boolean available) {
        ocrCheckBox.setDisable(!available);
        if (!available) ocrCheckBox.setSelected(false);
    }

    public Optional<Path> chooseFileToUpload() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Выберите документ");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Документы", "*.pdf", "*.docx", "*.txt"));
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

    public Optional<Path> chooseSaveReportFile(String suggestedName) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Сохранить отчёт");
        chooser.setInitialFileName(suggestedName);
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("PDF", "*.pdf"));
        File file = chooser.showSaveDialog(root.getScene().getWindow());
        return Optional.ofNullable(file).map(File::toPath);
    }

    /** Выбранная строка таблицы результата (значения ячеек по порядку столбцов). */
    public Optional<List<String>> selectedResultRow() {
        return Optional.ofNullable(resultTable.getSelectionModel().getSelectedItem());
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
    public void onShowText(Runnable h) { textButton.setOnAction(e -> h.run()); }
    public void onFindDuplicates(Runnable h) { duplicatesButton.setOnAction(e -> h.run()); }
    public void onSummarize(Runnable h) { summarizeButton.setOnAction(e -> h.run()); }
    public void onCreateReport(Runnable h) { createReportButton.setOnAction(e -> h.run()); }
    public void onShowReports(Runnable h) { reportsButton.setOnAction(e -> h.run()); }
    public void onDownloadReport(Runnable h) { downloadReportButton.setOnAction(e -> h.run()); }
    public void onSelectionChanged(Runnable h) {
        documentsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> h.run());
    }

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

    public void showText(String title, String text) {
        textTitle.setText(title);
        textArea.setText(text);
        textArea.positionCaret(0);
    }

    public void clearResult() {
        resultTitle.setText(RESULT_TITLE);
        resultTable.getColumns().clear();
        resultTable.getItems().clear();
        textTitle.setText(TEXT_TITLE);
        textArea.clear();
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
        uploadButton.setDisable(busy);
        refreshButton.setDisable(busy);
        downloadButton.setDisable(busy);
        deleteButton.setDisable(busy);
        classifyButton.setDisable(busy);
        extractButton.setDisable(busy);
        textButton.setDisable(busy);
        duplicatesButton.setDisable(busy);
        summarizeButton.setDisable(busy);
        createReportButton.setDisable(busy);
        reportsButton.setDisable(busy);
        downloadReportButton.setDisable(busy);
        progress.setVisible(busy || waiting);
        if (busy) statusLabel.showNeutral("Выполняется запрос…");
    }

    /** Ожидание фонового распознавания: индикатор крутится, кнопки остаются доступными. */
    public void setWaiting(boolean waiting) {
        this.waiting = waiting;
        progress.setVisible(busy || waiting);
    }

    public void showNeutral(String message) { statusLabel.showNeutral(message); }

    public void showInfo(String message) { statusLabel.showInfo(message); }

    public void showError(String message) { statusLabel.showError(message); }
}
