package org.coursework.client.ui.settings;

import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.coursework.client.ocr.RemoteOcrSettingsApi;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.NetworkCall;
import org.coursework.client.ui.common.Dialogs;
import org.coursework.client.ui.common.StatusLabel;
import org.coursework.client.ui.navigation.Navigator;
import org.coursework.network.protocol.OcrSettings;

import static org.coursework.client.ui.common.ReviewUi.label;

public final class OcrSettingsDialog {
    private final Dialog<Void> dialog = new Dialog<>();
    private final GridPane form = new GridPane();
    private final StatusLabel feedback = new StatusLabel();
    private final TextField dropScore = new TextField();
    private final TextField detThresh = new TextField();
    private final TextField boxThresh = new TextField();
    private final TextField detMaxSide = new TextField();
    private final TextField unclipRatio = new TextField();
    private final TextField minSize = new TextField();
    private final TextField maxCandidates = new TextField();
    private final RemoteOcrSettingsApi api;
    private final NetworkCall call;
    private final Button apply;
    private boolean loaded;

    public OcrSettingsDialog(RemoteOcrSettingsApi api, BackgroundExecutor executor, Navigator navigator) {
        this.api = api;
        this.call = new NetworkCall(executor, navigator, this::setBusy, feedback::showError);

        form.setHgap(16);
        form.setVgap(8);
        field(0, "Минимальная уверенность в тексте", dropScore);
        field(1, "Порог обнаружения текста", detThresh);
        field(2, "Порог уверенности для области текста", boxThresh);
        field(3, "Максимальная сторона кадра, пикс.", detMaxSide);
        field(4, "Коэффициент расширения области текста", unclipRatio);
        field(5, "Минимальный размер области, пикс.", minSize);
        field(6, "Максимальное число областей для проверки", maxCandidates);

        dialog.setTitle("Параметры OCR");
        var note = label("Изменения действуют со следующей задачи OCR.", "meta");
        note.setWrapText(true);
        dialog.getDialogPane().getStyleClass().add("ocr-settings-dialog");
        dialog.getDialogPane().setContent(new VBox(10, note, form, feedback));
        ButtonType applyType = new ButtonType("Применить", ButtonData.APPLY);
        dialog.getDialogPane().getButtonTypes().addAll(applyType, ButtonType.CLOSE);
        apply = (Button) dialog.getDialogPane().lookupButton(applyType);
        apply.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume();
            save();
        });
        setBusy(false);
    }

    private void field(int row, String name, TextField input) {
        var caption = label(name);
        caption.setLabelFor(input);
        input.setPrefColumnCount(8);
        GridPane.setHgrow(input, Priority.ALWAYS);
        form.addRow(row, caption, input);
    }

    public void show(Node anchor) {
        Dialogs.attach(dialog, anchor);
        dialog.setOnShowing(event -> load());
        dialog.showAndWait();
    }

    private void load() {
        feedback.showInfo("Загрузка параметров OCR…");
        call.run(api::load, result -> {
            if (result.settings() == null) {
                feedback.showError(result.error());
                return;
            }
            display(result.settings());
            feedback.setText("");
            loaded = true;
            setBusy(false);
        });
    }

    private void save() {
        OcrSettings settings;
        try {
            settings = new OcrSettings(decimal(dropScore), decimal(detThresh), decimal(boxThresh),
                    integer(detMaxSide), decimal(unclipRatio), decimal(minSize), integer(maxCandidates));
        } catch (NumberFormatException e) {
            feedback.showError("Заполните все поля числами. Для размеров и числа областей используйте целые значения.");
            return;
        }
        feedback.showInfo("Сохранение параметров OCR…");
        call.run(() -> api.save(settings), result -> {
            if (result.settings() == null) {
                feedback.showError(result.error());
                return;
            }
            display(result.settings());
            feedback.showInfo("Параметры сохранены и действуют для следующих задач OCR.");
        });
    }

    private void setBusy(boolean busy) {
        apply.setDisable(busy || !loaded);
        form.setDisable(busy || !loaded);
    }

    private void display(OcrSettings settings) {
        dropScore.setText(Double.toString(settings.dropScore()));
        detThresh.setText(Double.toString(settings.detThresh()));
        boxThresh.setText(Double.toString(settings.boxThresh()));
        detMaxSide.setText(Integer.toString(settings.detMaxSide()));
        unclipRatio.setText(Double.toString(settings.unclipRatio()));
        minSize.setText(Double.toString(settings.minSize()));
        maxCandidates.setText(Integer.toString(settings.maxCandidates()));
    }

    private static double decimal(TextField field) {
        double value = Double.parseDouble(field.getText().strip().replace(',', '.'));
        if (!Double.isFinite(value)) throw new NumberFormatException();
        return value;
    }

    private static int integer(TextField field) {
        return Integer.parseInt(field.getText().strip());
    }
}
