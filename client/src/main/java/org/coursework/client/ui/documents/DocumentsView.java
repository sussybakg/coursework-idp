package org.coursework.client.ui.documents;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.Separator;
import javafx.scene.control.SeparatorMenuItem;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.Toolbars;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import org.coursework.client.document.DocumentInfo;
import org.coursework.client.table.TableData;
import org.coursework.client.ui.common.StatusLabel;

@SuppressWarnings("deprecation")
public class DocumentsView {
    private static final String RESULT_TITLE = "Результат анализа";
    private static final String TEXT_TITLE = "Текст документа";

    private static final double RESULT_COLUMN_MIN_WIDTH = 120;

    private enum Need { NOTHING, DOCUMENT, RESULT_ROW }

    private static final class Command {
        private final String text;
        private final Need need;
        private final String permission;
        private final List<ButtonBase> buttons = new ArrayList<>();
        private final List<MenuItem> items = new ArrayList<>();
        private Runnable handler = () -> { };

        Command(String text, Need need, String permission) {
            this.text = text;
            this.need = need;
            this.permission = permission;
        }

        boolean allowed(Set<String> granted) {
            return permission == null || granted.contains(permission);
        }

        Button button() {
            Button button = new Button(text);
            button.setOnAction(e -> handler.run());
            buttons.add(button);
            return button;
        }

        MenuItem item() {
            MenuItem item = new MenuItem(text);
            item.setOnAction(e -> handler.run());
            items.add(item);
            return item;
        }

        void setDisabled(boolean disabled) {
            buttons.forEach(b -> b.setDisable(disabled));
            items.forEach(i -> i.setDisable(disabled));
        }
    }

    private final Command upload = new Command("Загрузить…", Need.NOTHING, "DOCUMENT_CREATE");
    private final Command download = new Command("Скачать…", Need.DOCUMENT, "DOCUMENT_READ");
    private final Command delete = new Command("Удалить", Need.DOCUMENT, "DOCUMENT_DELETE");
    private final Command metadata = new Command("Свойства документа…", Need.DOCUMENT, "DOCUMENT_READ");
    private final Command refresh = new Command("Обновить", Need.NOTHING, null);
    private final Command classify = new Command("Классифицировать", Need.DOCUMENT, "BASIC_ANALYSIS");
    private final Command extract = new Command("Извлечь поля", Need.DOCUMENT, "BASIC_ANALYSIS");
    private final Command summarize = new Command("Суммаризация", Need.DOCUMENT, "BASIC_ANALYSIS");
    private final Command showText = new Command("Показать текст", Need.DOCUMENT, "DOCUMENT_READ");
    private final Command duplicates = new Command("Найти дубликаты", Need.NOTHING, "BASIC_ANALYSIS");
    private final Command createReport = new Command("Создать отчёт (PDF)…", Need.DOCUMENT, "CREATE_REPORT");
    private final Command reports = new Command("Мои отчёты", Need.NOTHING, "CREATE_REPORT");
    private final Command downloadReport = new Command("Скачать отчёт…", Need.RESULT_ROW, "CREATE_REPORT");
    private final List<Command> commands = List.of(upload, download, delete, metadata, refresh, classify, extract,
            summarize, showText, duplicates, createReport, reports, downloadReport);

    private final MenuButton analysisMenu = new MenuButton("Анализ");
    private final MenuButton reportsMenu = new MenuButton("Отчёты");
    private final CheckBox ocrCheckBox = new CheckBox("Распознавать через OCR");

    private final ObservableList<DocumentInfo> allDocuments = FXCollections.observableArrayList();
    private final FilteredList<DocumentInfo> visibleDocuments = new FilteredList<>(allDocuments, d -> true);
    private final TextField filterField = new TextField();
    private final Label countLabel = new Label();
    private final TableView<DocumentInfo> documentsTable = new TableView<>(visibleDocuments);

    private final TabPane detailTabs = new TabPane();
    private final Tab resultTab = new Tab("Результат");
    private final Tab textTab = new Tab("Текст");
    private final Label resultTitle = new Label(RESULT_TITLE);
    private final TableView<List<String>> resultTable = new TableView<>();
    private final Label textTitle = new Label(TEXT_TITLE);
    private final TextArea textArea = new TextArea();

    private final StatusLabel statusLabel = new StatusLabel();
    private final ProgressBar progress = new ProgressBar(ProgressBar.INDETERMINATE_PROGRESS);
    private final BorderPane root = new BorderPane();
    private boolean busy;
    private boolean waiting;

    private final Set<String> granted;

    public DocumentsView(Set<String> granted) {
        this.granted = granted;
        metadata.handler = this::showMetadata;
        root.setTop(buildToolbar());
        root.setCenter(buildContent());
        root.setBottom(buildStatusBar());
        wireInteractions();
        updateCount();
        updateEnabled();
    }

    private Node buildToolbar() {
        Button uploadButton = upload.button();
        uploadButton.getStyleClass().add("accent");
        Button deleteButton = delete.button();
        deleteButton.getStyleClass().addAll("button-outlined", "danger");
        Button downloadButton = download.button();
        Button refreshButton = refresh.button();

        fillMenu(analysisMenu, List.of(metadata), List.of(classify, extract, summarize), List.of(showText, duplicates));
        fillMenu(reportsMenu, List.of(createReport), List.of(reports, downloadReport));

        ocrCheckBox.setTooltip(new Tooltip("Для PDF-сканов без текстового слоя. Работает медленнее обычного чтения."));

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        for (Button button : List.of(uploadButton, downloadButton, deleteButton)) {
            button.setMinWidth(Toolbars.ACTION_BUTTON_WIDTH);
        }
        uploadButton.setVisible(upload.allowed(granted));
        uploadButton.setManaged(upload.allowed(granted));
        downloadButton.setVisible(download.allowed(granted));
        downloadButton.setManaged(download.allowed(granted));
        deleteButton.setVisible(delete.allowed(granted));
        deleteButton.setManaged(delete.allowed(granted));
        ocrCheckBox.setVisible(granted.contains("BASIC_ANALYSIS"));
        ocrCheckBox.setManaged(granted.contains("BASIC_ANALYSIS"));

        HBox bar = new HBox(8, uploadButton, downloadButton, deleteButton, vertical(), analysisMenu, reportsMenu,
                spacer, ocrCheckBox, vertical(), refreshButton);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(10, 16, 10, 16));

        return new VBox(bar, new Separator());
    }

    @SafeVarargs
    private void fillMenu(MenuButton menu, List<Command>... groups) {
        for (List<Command> group : groups) {
            List<Command> allowed = group.stream().filter(c -> c.allowed(granted)).toList();
            if (allowed.isEmpty()) continue;
            if (!menu.getItems().isEmpty()) menu.getItems().add(new SeparatorMenuItem());
            allowed.forEach(c -> menu.getItems().add(c.item()));
        }
        menu.setVisible(!menu.getItems().isEmpty());
        menu.setManaged(!menu.getItems().isEmpty());
    }

    private static Separator vertical() {
        Separator separator = new Separator(Orientation.VERTICAL);
        separator.setPadding(new Insets(2, 4, 2, 4));
        return separator;
    }

    private Node buildContent() {
        documentsTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        documentsTable.getColumns().add(documentColumn("Файл", d -> d.filename().isEmpty() ? "—" : d.filename()));
        documentsTable.getColumns().add(documentColumn("Формат", DocumentInfo::format));
        documentsTable.getColumns().add(documentColumn("Размер", DocumentInfo::sizeText));
        documentsTable.getColumns().get(0).setPrefWidth(240);
        documentsTable.getColumns().get(1).setPrefWidth(70);
        documentsTable.getColumns().get(2).setPrefWidth(80);
        documentsTable.getColumns().get(0).setMinWidth(160);
        documentsTable.getColumns().get(1).setMinWidth(70);
        documentsTable.getColumns().get(2).setMinWidth(80);
        documentsTable.setPlaceholder(placeholder("Документов нет", "Нажмите «Загрузить…», чтобы добавить первый"));

        filterField.setPromptText("Поиск по названию");
        HBox.setHgrow(filterField, Priority.ALWAYS);
        Label heading = new Label("Документы");
        heading.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        countLabel.setStyle("-fx-text-fill: -color-fg-muted;");
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        HBox titleRow = new HBox(8, heading, grow, countLabel);
        titleRow.setAlignment(Pos.CENTER_LEFT);

        VBox left = new VBox(8, titleRow, filterField, documentsTable);
        VBox.setVgrow(documentsTable, Priority.ALWAYS);
        left.setPadding(new Insets(12, 8, 12, 16));
        left.setMinWidth(300);

        resultTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        resultTable.setPlaceholder(placeholder("Здесь появится результат",
                "Выберите документ и запустите анализ в меню «Анализ»"));
        resultTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        VBox resultBox = new VBox(8, resultTitle, resultTable);
        VBox.setVgrow(resultTable, Priority.ALWAYS);
        resultBox.setPadding(new Insets(12, 0, 0, 0));
        resultTab.setContent(resultBox);

        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPromptText("Выберите документ и нажмите «Показать текст» в меню «Анализ» или дважды щёлкните по документу");
        textTitle.setStyle("-fx-font-weight: bold; -fx-font-size: 14px;");
        Button copyButton = new Button("Копировать");
        copyButton.getStyleClass().add("flat");
        copyButton.disableProperty().bind(textArea.textProperty().isEmpty());
        copyButton.setOnAction(e -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(textArea.getText());
            Clipboard.getSystemClipboard().setContent(content);
            statusLabel.showNeutral("Текст скопирован в буфер обмена");
        });
        Region textGrow = new Region();
        HBox.setHgrow(textGrow, Priority.ALWAYS);
        HBox textHeader = new HBox(8, textTitle, textGrow, copyButton);
        textHeader.setAlignment(Pos.CENTER_LEFT);
        VBox textBox = new VBox(8, textHeader, textArea);
        VBox.setVgrow(textArea, Priority.ALWAYS);
        textBox.setPadding(new Insets(12, 0, 0, 0));
        textTab.setContent(textBox);

        detailTabs.getTabs().addAll(resultTab, textTab);
        detailTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        BorderPane right = new BorderPane(detailTabs);
        right.setPadding(new Insets(12, 16, 12, 8));
        right.setMinWidth(380);

        SplitPane split = new SplitPane(left, right);
        split.setDividerPositions(0.38);
        split.setStyle("-fx-background-color: transparent; -fx-padding: 0;");
        return split;
    }

    private Node buildStatusBar() {
        progress.setPrefWidth(120);
        progress.setVisible(false);
        progress.managedProperty().bind(progress.visibleProperty());
        Region grow = new Region();
        HBox.setHgrow(grow, Priority.ALWAYS);
        statusLabel.setMaxWidth(Double.MAX_VALUE);
        HBox bar = new HBox(12, statusLabel, grow, progress);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(8, 16, 8, 16));
        bar.setMinHeight(36);
        bar.setStyle("-fx-border-color: -color-border-default transparent transparent transparent;");
        return bar;
    }

    private void wireInteractions() {
        filterField.textProperty().addListener((obs, oldValue, text) -> {
            String query = text == null ? "" : text.trim().toLowerCase();
            visibleDocuments.setPredicate(d -> query.isEmpty() || d.toString().toLowerCase().contains(query));
            updateCount();
        });

        documentsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> updateEnabled());
        resultTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> updateEnabled());

        documentsTable.setRowFactory(table -> {
            TableRow<DocumentInfo> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2 && !row.isEmpty() && !busy) {
                    showText.handler.run();
                }
            });
            return row;
        });
        documentsTable.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DELETE && !busy && selected().isPresent()) delete.handler.run();
        });
        ContextMenu contextMenu = new ContextMenu();
        for (Command command : List.of(download, showText, delete)) {
            if (command.allowed(granted)) contextMenu.getItems().add(command.item());
        }
        documentsTable.setContextMenu(contextMenu);
    }

    private static Node placeholder(String title, String hint) {
        Label main = new Label(title);
        main.setStyle("-fx-font-weight: bold; -fx-text-fill: -color-fg-muted;");
        Label sub = new Label(hint);
        sub.setWrapText(true);
        sub.setStyle("-fx-text-fill: -color-fg-subtle;");
        sub.setMaxWidth(280);
        sub.setAlignment(Pos.CENTER);
        VBox box = new VBox(4, main, sub);
        box.setAlignment(Pos.CENTER);
        return box;
    }

    private static TableColumn<DocumentInfo, String> documentColumn(String title, Function<DocumentInfo, String> value) {
        TableColumn<DocumentInfo, String> column = new TableColumn<>(title);
        column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(value.apply(cell.getValue())));
        return column;
    }

    private void updateCount() {
        int total = allDocuments.size();
        int shown = visibleDocuments.size();
        countLabel.setText(total == 0 ? "" : shown == total ? String.valueOf(total) : shown + " из " + total);
    }

    private void updateEnabled() {
        boolean hasDocument = documentsTable.getSelectionModel().getSelectedItem() != null;
        boolean hasRow = resultTable.getSelectionModel().getSelectedItem() != null;
        for (Command command : commands) {
            boolean missing = switch (command.need) {
                case NOTHING -> false;
                case DOCUMENT -> !hasDocument;
                case RESULT_ROW -> !hasRow;
            };
            command.setDisabled(busy || missing);
        }
        analysisMenu.setDisable(busy);
        reportsMenu.setDisable(busy);
    }

    public Parent root() { return root; }

    public Optional<DocumentInfo> selected() {
        return Optional.ofNullable(documentsTable.getSelectionModel().getSelectedItem());
    }

    public boolean ocrRequired() { return ocrCheckBox.isSelected(); }

    public void setOcrAvailable(boolean available) {
        ocrCheckBox.setDisable(!available);
        if (!available) ocrCheckBox.setSelected(false);
    }

    public Optional<Path> chooseFileToUpload() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Выберите документ");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Документы", "*.pdf", "*.docx", "*.txt"));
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

    private void showMetadata() {
        selected().ifPresent(document -> {
            GridPane grid = new GridPane();
            grid.setHgap(16);
            grid.setVgap(8);
            String[][] rows = {
                    {"Файл", document.filename()},
                    {"Формат", document.format()},
                    {"Размер", document.sizeText() + (document.sizeBytes() > 0 ? " (" + document.sizeBytes() + " байт)" : "")},
                    {"Тип документа", document.documentType()},
                    {"Статус", document.status()},
                    {"Загружен", document.uploadedAt()},
                    {"SHA-256", document.sha256()},
                    {"Ключ хранилища", document.storageKey()}
            };
            for (int i = 0; i < rows.length; i++) {
                Label name = new Label(rows[i][0]);
                name.setStyle("-fx-text-fill: -color-fg-muted;");
                TextField value = new TextField(rows[i][1].isEmpty() ? "—" : rows[i][1]);
                value.setEditable(false);
                value.setPrefColumnCount(34);
                grid.add(name, 0, i);
                grid.add(value, 1, i);
            }
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            Dialogs.attach(alert, root);
            alert.setTitle("Свойства документа");
            alert.setHeaderText(null);
            alert.getDialogPane().setContent(grid);
            alert.showAndWait();
        });
    }

    public Optional<List<String>> selectedResultRow() {
        return Optional.ofNullable(resultTable.getSelectionModel().getSelectedItem());
    }

    public boolean confirmDelete(DocumentInfo document) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "Удалить документ «" + document + "»? Действие необратимо.", ButtonType.OK, ButtonType.CANCEL);
        alert.setHeaderText(null);
        Dialogs.attach(alert, root);
        return alert.showAndWait().filter(button -> button == ButtonType.OK).isPresent();
    }

    public void onUpload(Runnable h) { upload.handler = h; }
    public void onRefresh(Runnable h) { refresh.handler = h; }
    public void onDownload(Runnable h) { download.handler = h; }
    public void onDelete(Runnable h) { delete.handler = h; }
    public void onClassify(Runnable h) { classify.handler = h; }
    public void onExtract(Runnable h) { extract.handler = h; }
    public void onShowText(Runnable h) { showText.handler = h; }
    public void onFindDuplicates(Runnable h) { duplicates.handler = h; }
    public void onSummarize(Runnable h) { summarize.handler = h; }
    public void onCreateReport(Runnable h) { createReport.handler = h; }
    public void onShowReports(Runnable h) { reports.handler = h; }
    public void onDownloadReport(Runnable h) { downloadReport.handler = h; }
    public void onSelectionChanged(Runnable h) {
        documentsTable.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> h.run());
    }

    public void setDocuments(List<DocumentInfo> documents) {
        allDocuments.setAll(documents);
        updateCount();
    }

    public void showTable(String title, TableData data) {
        resultTitle.setText(title);
        resultTable.getColumns().clear();
        for (int i = 0; i < data.columns().size(); i++) {
            int index = i;
            TableColumn<List<String>, String> column = new TableColumn<>(data.columns().get(i));
            column.setCellValueFactory(cell -> new ReadOnlyStringWrapper(
                    index < cell.getValue().size() ? cell.getValue().get(index) : ""));
            column.setMinWidth(RESULT_COLUMN_MIN_WIDTH);
            resultTable.getColumns().add(column);
        }
        resultTable.getItems().setAll(data.rows());
        detailTabs.getSelectionModel().select(resultTab);
    }

    public void showText(String title, String text) {
        textTitle.setText(title);
        textArea.setText(text);
        textArea.positionCaret(0);
        detailTabs.getSelectionModel().select(textTab);
    }

    public void clearResult() {
        resultTitle.setText(RESULT_TITLE);
        resultTable.getColumns().clear();
        resultTable.getItems().clear();
        textTitle.setText(TEXT_TITLE);
        textArea.clear();
        detailTabs.getSelectionModel().select(resultTab);
    }

    public void setBusy(boolean busy) {
        this.busy = busy;
        updateEnabled();
        progress.setVisible(busy || waiting);
        if (busy) statusLabel.showNeutral("Выполняется запрос…");
    }

    public void setWaiting(boolean waiting) {
        this.waiting = waiting;
        progress.setVisible(busy || waiting);
    }

    public void showNeutral(String message) { statusLabel.showNeutral(message); }

    public void showInfo(String message) { statusLabel.showInfo(message); }

    public void showError(String message) { statusLabel.showError(message); }
}
