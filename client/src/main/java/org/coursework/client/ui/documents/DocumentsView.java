package org.coursework.client.ui.documents;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import javafx.beans.binding.Bindings;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.css.PseudoClass;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TitledPane;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import org.coursework.client.document.DocumentInfo;
import org.coursework.client.table.TableData;
import org.coursework.client.ui.common.PageState;

import static org.coursework.client.ui.common.ReviewUi.*;

public final class DocumentsView {
    private static final PseudoClass ANALYSIS_EXPANDED = PseudoClass.getPseudoClass("analysis-expanded");

    private final BorderPane root = new BorderPane();
    private final PageState state = new PageState();
    private final ObservableList<DocumentInfo> all = FXCollections.observableArrayList();
    private final ObservableList<DocumentInfo> documents = FXCollections.unmodifiableObservableList(all);
    private final FilteredList<DocumentInfo> filtered = new FilteredList<>(all);
    private final ListView<DocumentInfo> list = new ListView<>(filtered);
    private final Label count = label("", "meta");
    private final TextField search = search("Поиск по названию");
    private final StackPane preview = new StackPane();
    private final HBox fileHeading = row();
    private final ProgressIndicator progress = new ProgressIndicator();
    private final StackPane detail = new StackPane();
    private final VBox resultPane = new VBox(16);
    private final ScrollPane resultScroll = new ScrollPane(resultPane);
    private final Label formatValue = new Label();
    private final Label sizeValue = new Label();
    private final Label dateValue = new Label();
    private final Label statusValue = new Label();
    private final VBox result = new VBox(6);
    private final Label notification = label("", "meta");
    private final CheckBox ocr = new CheckBox("Распознавать через OCR");
    private final CheckBox refreshText = new CheckBox("Извлечь текст заново");
    private final TitledPane analysisOptions = new TitledPane("Дополнительные параметры анализа", new VBox(8, refreshText, ocr));
    private final TextArea extractedText = new TextArea();
    private final ToggleButton resultTab = new ToggleButton("Результат");
    private final ToggleButton textTab = new ToggleButton("Текст");
    private final ToggleButton expandResults = new ToggleButton();
    final Button report = button("Отчёт", "secondary");
    final Button open = button("Открыть", "ghost");
    final Button upload = button("Загрузить", "primary");
    final Button statistics = button("Статистика", "secondary");
    final Button analyzeRight = button("Анализировать", "primary");
    private final Set<String> permissions;
    private final boolean allowAnalysis;
    private Runnable retryPreview = () -> {};
    private boolean busy;
    private boolean reading;

    public DocumentsView(Set<String> permissions) {
        this.permissions = permissions;
        allowAnalysis = permissions.contains("DOCUMENT_ANALYSIS");
        VBox center = createPreview();
        VBox right = createDetail();
        HBox content = new HBox(20, center, right);
        content.getStyleClass().add("review-content");
        HBox.setHgrow(center, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        HBox.setMargin(center, new Insets(20, 0, 20, 0));
        center.visibleProperty().bind(expandResults.selectedProperty().not());
        center.managedProperty().bind(center.visibleProperty());
        expandResults.selectedProperty().addListener((obs, previous, expanded) ->
                content.pseudoClassStateChanged(ANALYSIS_EXPANDED, expanded));
        root.setLeft(createSidebar());
        root.setCenter(content);
        list.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> updateSelection());
        updateSelection();
    }

    private VBox createSidebar() {
        search.textProperty().addListener((obs, old, text) -> {
            String query = text.strip().toLowerCase(Locale.ROOT);
            filtered.setPredicate(document -> document.filename().toLowerCase(Locale.ROOT).contains(query));
            updateSummary();
        });
        VBox sidebar = new VBox(12, count, searchBox(search), list, statistics, upload);
        statistics.setMaxWidth(Double.MAX_VALUE);
        statistics.setVisible(allowAnalysis);
        statistics.setManaged(allowAnalysis);
        sidebar.getStyleClass().add("document-sidebar");
        list.getStyleClass().add("document-list");
        list.setFixedCellSize(50);
        list.setPlaceholder(placeholder("Документов пока нет.\nЗагрузите первый файл."));
        list.setCellFactory(ignored -> new ListCell<>() {
            {
                setAlignment(Pos.CENTER);
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            }

            @Override
            protected void updateItem(DocumentInfo item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setAccessibleText(null);
                    return;
                }
                Label title = label(item.filename(), "file-name");
                title.setMinWidth(0);
                title.setMaxWidth(Double.MAX_VALUE);
                title.setEllipsisString("…");
                VBox titles = new VBox(2, title, label(item.sizeText() + ", " + format(item), "meta"));
                titles.setAlignment(Pos.CENTER_LEFT);
                HBox.setHgrow(titles, Priority.ALWAYS);
                titles.setMinWidth(0);
                HBox itemContent = row(fileIcon(format(item), 16), titles);
                itemContent.setFillHeight(false);
                setGraphic(itemContent);
                setAccessibleText(item.filename() + ", " + item.sizeText() + ", " + format(item));
            }
        });
        VBox.setVgrow(list, Priority.ALWAYS);
        upload.setMaxWidth(Double.MAX_VALUE);
        if (!permissions.contains("DOCUMENT_CREATE")) {
            upload.setVisible(false);
            upload.setManaged(false);
        }
        return sidebar;
    }

    private VBox createPreview() {
        open.setGraphic(icon(EXTERNAL, 16, "#78716C"));
        progress.getStyleClass().add("preview-progress");
        progress.setMinSize(16, 16);
        progress.setMaxSize(16, 16);
        progress.managedProperty().bind(progress.visibleProperty());
        progress.setVisible(false);
        fileHeading.setMinWidth(0);
        HBox.setHgrow(fileHeading, Priority.ALWAYS);
        HBox toolbar = row(fileHeading, progress, report, open);
        toolbar.getStyleClass().add("preview-toolbar");
        VBox center = new VBox(toolbar, preview);
        center.getStyleClass().addAll("card", "preview-card");
        center.setMinWidth(0);
        VBox.setVgrow(preview, Priority.ALWAYS);
        return center;
    }

    private VBox createDetail() {
        ToggleGroup details = new ToggleGroup();
        resultTab.getStyleClass().add("section-tab");
        textTab.getStyleClass().add("section-tab");
        expandResults.getStyleClass().add("expand-results");
        expandResults.textProperty().bind(Bindings.when(expandResults.selectedProperty())
                .then("Свернуть").otherwise("Развернуть"));
        resultTab.setToggleGroup(details);
        textTab.setToggleGroup(details);
        resultTab.setSelected(true);
        details.selectedToggleProperty().addListener((obs, old, selected) -> {
            if (selected == null) details.selectToggle(old);
            else changeDetail();
        });

        GridPane metadata = new GridPane();
        metadata.getStyleClass().add("metadata");
        metadata.addRow(0, label("Формат", "meta"), formatValue);
        metadata.addRow(1, label("Размер", "meta"), sizeValue);
        metadata.addRow(2, label("Дата загрузки", "meta"), dateValue);
        metadata.addRow(3, label("Статус", "meta"), statusValue);
        notification.setWrapText(true);
        notification.managedProperty().bind(notification.visibleProperty());
        notification.setVisible(false);
        resultPane.getChildren().setAll(label("Метаданные", "subheading"), metadata,
                label("Результат анализа", "subheading"), result, notification);
        extractedText.setEditable(false);
        extractedText.setWrapText(true);
        extractedText.getStyleClass().add("preview-text");
        analyzeRight.setMaxWidth(Double.MAX_VALUE);
        resultScroll.setFitToWidth(true);
        resultScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        resultPane.setMinWidth(0);
        result.setMinWidth(0);
        resultScroll.getStyleClass().add("detail-scroll");
        detail.getChildren().setAll(resultScroll, extractedText);
        VBox.setVgrow(detail, Priority.ALWAYS);
        VBox right = new VBox(14, row(resultTab, textTab, spacer(), expandResults), detail, analysisOptions, analyzeRight);
        right.setMaxHeight(Double.MAX_VALUE);
        right.getStyleClass().addAll("card", "padded-card", "document-detail");
        refreshText.setTooltip(new Tooltip("Если флажок снят, анализ использует текст из базы данных при его наличии."));
        analysisOptions.getStyleClass().add("analysis-options");
        analysisOptions.setAnimated(false);
        analysisOptions.setExpanded(false);
        analysisOptions.setVisible(allowAnalysis);
        analysisOptions.managedProperty().bind(analysisOptions.visibleProperty());
        ocr.managedProperty().bind(ocr.visibleProperty());
        ocr.setVisible(false);
        changeDetail();
        return right;
    }

    private void changeDetail() {
        boolean text = textTab.isSelected();
        extractedText.setVisible(text);
        extractedText.setManaged(text);
        resultScroll.setVisible(!text);
        resultScroll.setManaged(!text);
    }

    public Parent root() { return root; }
    public PageState state() { return state; }
    public ObservableList<DocumentInfo> documents() { return documents; }
    public DocumentInfo selected() { return list.getSelectionModel().getSelectedItem(); }
    boolean useOcr() {
        DocumentInfo doc = selected();
        return doc != null && allowAnalysis && doc.isPdf() && ocr.isSelected();
    }
    boolean refreshText() { return refreshText.isSelected(); }
    void showResultTab() { resultTab.setSelected(true); }
    void showTextTab() { textTab.setSelected(true); }

    void onSelection(java.util.function.Consumer<DocumentInfo> action) {
        list.getSelectionModel().selectedItemProperty().addListener((obs, old, selected) -> action.accept(selected));
    }

    void selectDocument(DocumentInfo document) {
        if (!filtered.contains(document)) search.clear();
        list.getSelectionModel().select(document);
    }

    void setDocuments(List<DocumentInfo> items, String selectKey, boolean clearFilter) {
        if (clearFilter) search.clear();
        if (selectKey == null && selected() != null) selectKey = selected().storageKey();
        final String key = selectKey;
        all.setAll(items);
        filtered.stream().filter(item -> Objects.equals(key, item.storageKey())).findFirst()
                .ifPresent(list.getSelectionModel()::select);
        if (selected() == null && key == null && !filtered.isEmpty()) list.getSelectionModel().selectFirst();
        updateSummary();
    }

    void updateDocumentStatus(String storageKey, String status) {
        for (int i = 0; i < all.size(); i++) {
            DocumentInfo current = all.get(i);
            if (!Objects.equals(storageKey, current.storageKey())) continue;
            if (Objects.equals(status, current.status())) return;

            DocumentInfo updated = new DocumentInfo(current.storageKey(), current.filename(), current.format(),
                    current.sizeBytes(), current.sha256(), status, current.uploadedAt(), current.documentType());
            boolean wasSelected = current.equals(selected());
            all.set(i, updated);
            if (wasSelected) list.getSelectionModel().select(updated);
            return;
        }
    }

    void installActions(List<MenuItem> items) {
        ContextMenu menu = new ContextMenu();
        menu.getItems().setAll(items);
        list.setContextMenu(menu);
    }

    void onRetry(Runnable retry) { retryPreview = retry; }

    private void updateSummary() {
        int found = filtered.size();
        String suffix = found != all.size() ? " из " + all.size() : "";
        int unit = found % 10;
        String word = found % 100 >= 11 && found % 100 <= 14 ? "документов"
                : unit == 1 ? "документ" : unit >= 2 && unit <= 4 ? "документа" : "документов";
        count.setText(found + " " + word + suffix);
        if (found == 0) list.setPlaceholder(placeholder(all.isEmpty() ? "Документов пока нет.\nЗагрузите первый файл."
                : "По этому запросу ничего не найдено."));
        state.summary("Документов: " + all.size() + ", Выбрано: " + (selected() == null ? 0 : 1));
    }

    private void updateSelection() {
        DocumentInfo doc = selected();
        fileHeading.getChildren().clear();
        if (doc == null) {
            fileHeading.getChildren().add(label("Предпросмотр", "muted"));
        } else {
            Label name = label(doc.filename(), "file-name");
            name.setMinWidth(0);
            HBox.setHgrow(name, Priority.ALWAYS);
            fileHeading.getChildren().setAll(fileIcon(format(doc), 16), name, status(doc));
        }
        boolean pdf = doc != null && doc.isPdf() && allowAnalysis;
        // Preserve the preference while other types are selected.
        ocr.setVisible(pdf);
        formatValue.setText(doc == null ? "-" : format(doc));
        sizeValue.setText(doc == null ? "-" : size(doc));
        dateValue.setText(doc == null ? "-" : date(doc.uploadedAt()));
        statusValue.setGraphic(doc == null ? null : status(doc));
        statusValue.setText(doc == null ? "-" : null);
        updateSummary();
        updateButtons();
    }

    void setBusy(boolean busy) {
        this.busy = busy;
        updateButtons();
        updateState();
    }

    private void updateButtons() {
        boolean none = selected() == null;
        statistics.setDisable(busy);
        upload.setDisable(busy);
        open.setDisable(none || busy);
        report.setDisable(none || busy || !permissions.contains("REPORT_MANAGE"));
        analyzeRight.setDisable(none || busy || !allowAnalysis);
        analysisOptions.setDisable(none || busy);
    }

    private void updateState() {
        if (notification.isVisible() && notification.getStyleClass().contains("error-text")) state.error();
        else if (reading || busy) state.busy(true);
        else if (preview.getChildren().stream().anyMatch(node -> node.getStyleClass().contains("preview-error"))) state.error();
        else state.ready();
    }

    void clearNotification() {
        notification.setVisible(false);
        updateState();
    }

    void notification(String message, boolean error) {
        notification.setText(message);
        notification.getStyleClass().setAll("label", "meta", error ? "error-text" : "muted");
        notification.setVisible(message != null && !message.isBlank());
        updateState();
    }

    void setAnalysis(String text, TableData fields, String extraction) {
        Label output = label(text == null ? "Здесь появится результат. Выберите документ и запустите анализ." : text,
                text == null ? "muted" : "analysis-output");
        output.setWrapText(true);
        result.getChildren().setAll(output);
        if (fields != null) {
            TableView<List<String>> fieldTable = new TableView<>();
            table(fieldTable, "Поля не найдены.");
            fieldTable.getStyleClass().add("analysis-fields");
            fieldTable.setColumnResizePolicy(TableView.UNCONSTRAINED_RESIZE_POLICY);
            fieldTable.setFixedCellSize(-1);
            fieldTable.setMinWidth(0);
            Text measure = new Text();
            measure.setFont(Font.font("LINE Seed JP", 13));
            for (int i = 0; i < fields.columns().size(); i++) {
                int index = i;
                String heading = fields.columns().get(i);
                measure.setText(heading.toUpperCase(Locale.ROOT));
                double width = measure.getLayoutBounds().getWidth();
                for (List<String> field : fields.rows()) {
                    measure.setText(field.get(index));
                    width = Math.max(width, measure.getLayoutBounds().getWidth());
                }
                fieldTable.getColumns().add(column(heading, Math.max(90, Math.ceil(width) + 32), field -> {
                    Label value = label(field.get(index));
                    value.setMaxWidth(Double.MAX_VALUE);
                    value.setTooltip(new Tooltip(value.getText()));
                    return value;
                }));
            }
            fieldTable.getItems().setAll(fields.rows());
            fieldTable.setPrefHeight(48 + 36 * Math.max(2, Math.min(7, fields.rows().size())));
            result.getChildren().addAll(label("Извлечённые поля", "subheading"), fieldTable);
        }
        extractedText.setText(extraction == null ? "" : extraction);
        extractedText.setPromptText("Текст появится после анализа документа.");
        extractedText.positionCaret(0);
    }

    void loading() {
        VBox skeleton = new VBox(12);
        skeleton.getStyleClass().add("skeleton");
        for (double width : new double[] { 0.72, 0.91, 0.57 }) {
            Region bar = new Region();
            bar.getStyleClass().add("skeleton-bar");
            bar.maxWidthProperty().bind(skeleton.widthProperty().multiply(width));
            skeleton.getChildren().add(bar);
        }
        StackPane.setAlignment(skeleton, Pos.TOP_LEFT);
        preview.getChildren().setAll(skeleton);
        reading = true;
        progress.setVisible(true);
        updateState();
    }

    void showPreview(DocumentInfo doc, DocumentPreview output) {
        reading = false;
        progress.setVisible(false);
        Node content;
        if (doc == null || output == null) {
            content = centered(fileIcon("", 48), placeholder("Выберите документ для просмотра"));
        } else {
            content = switch (output.mode()) {
                case ERROR -> errorPreview(output.error());
                case PLACEHOLDER -> filePlaceholder(doc);
                case TEXT -> textPreview(output);
                case IMAGE -> imagePreview(output);
            };
        }
        preview.getChildren().setAll(content);
        updateState();
    }

    private Node errorPreview(String reason) {
        Label message = label("Не удалось прочитать файл", "error-text", "strong");
        Label explanation = label(reason, "meta", "error-text");
        explanation.setWrapText(true);
        var retry = button("Повторить", "secondary");
        retry.setOnAction(event -> retryPreview.run());
        HBox banner = row(icon(ALERT, 16, "#DC2626"), new VBox(3, message, explanation), spacer(), retry);
        banner.getStyleClass().add("inline-error");
        VBox box = new VBox(banner);
        box.getStyleClass().add("preview-error");
        return box;
    }

    private Node filePlaceholder(DocumentInfo doc) {
        String format = format(doc);
        String explanation = switch (format) {
            case "PDF" -> "Предпросмотр PDF недоступен в приложении. Доступны метаданные и анализ.";
            case "DOCX" -> "Предпросмотр DOCX недоступен. Доступны метаданные и анализ.";
            default -> "Предпросмотр недоступен.";
        };
        Label body = placeholder(explanation);
        body.setMaxWidth(325);
        Button system = button("Открыть в системе", "ghost");
        system.setGraphic(icon(EXTERNAL, 16, "#78716C"));
        system.disableProperty().bind(open.disableProperty());
        system.setOnAction(event -> open.fire());
        Label title = label(doc.filename(), "subheading");
        title.setWrapText(true);
        return centered(fileIcon(format, 48), title, label(size(doc) + ", " + date(doc.uploadedAt()), "meta"),
                status(doc), body, system);
    }

    private Node textPreview(DocumentPreview output) {
        String text = output.text();
        TextArea area = new TextArea(text);
        area.getStyleClass().add("preview-text");
        area.setEditable(false);
        area.setWrapText(false);
        area.positionCaret(0);
        long lines = text.isEmpty() ? 0 : text.lines().count();
        HBox stats = row(label("строк: " + lines + ", символов: " + text.codePointCount(0, text.length()), "meta"));
        if (output.limited()) stats.getChildren().addAll(spacer(), label("Показаны первые 2 МБ", "meta"));
        VBox result = new VBox(8, stats, area);
        result.getStyleClass().add("text-preview-pane");
        VBox.setVgrow(area, Priority.ALWAYS);
        return result;
    }

    private Node imagePreview(DocumentPreview output) {
        ImageView image = new ImageView(output.image());
        image.setPreserveRatio(true);
        StackPane frame = new StackPane(image);
        frame.getStyleClass().add("image-preview");
        frame.setMinSize(0, 0);
        image.fitWidthProperty().bind(Bindings.max(0, frame.widthProperty().subtract(36)));
        image.fitHeightProperty().bind(Bindings.max(0, frame.heightProperty().subtract(36)));
        return frame;
    }

    private static VBox centered(Node... nodes) {
        VBox box = new VBox(9, nodes);
        box.setAlignment(Pos.CENTER);
        box.getStyleClass().add("centered-preview");
        return box;
    }

    static String format(DocumentInfo doc) {
        return doc.format().isBlank() ? "Файл" : doc.format().toUpperCase(Locale.ROOT);
    }

    private static String size(DocumentInfo doc) { return doc.sizeText().isBlank() ? "0 Б" : doc.sizeText(); }

    private static Label status(DocumentInfo doc) {
        return switch (doc.status()) {
            case "PROCESSING" -> statusLabel("В обработке", "warning");
            case "FAILED" -> statusLabel("Ошибка", "error");
            case "UPLOADED", "PROCESSED" -> statusLabel("Готов", "success");
            default -> statusLabel("-", "neutral");
        };
    }
}
