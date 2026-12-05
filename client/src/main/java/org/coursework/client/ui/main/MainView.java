package org.coursework.client.ui.main;

import java.util.LinkedHashMap;
import java.util.Map;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.coursework.client.ui.common.PageState;
import org.coursework.client.ui.common.ReviewUi;
import org.coursework.client.ui.settings.SettingsView;

import static org.coursework.client.ui.common.ReviewUi.*;

public class MainView {
    public record Page(Parent root, PageState state) {}

    private final BorderPane root = new BorderPane();
    private final Button logout = button("Выйти", "danger");
    private final Label summary = label("", "meta");
    private final Label statusText = label("", "meta");
    private final Label statusDot = label("●", "status-dot");
    private final Label error = label("", "meta", "error-text");
    private final ToggleGroup tabs = new ToggleGroup();
    private final Map<ToggleButton, Page> pages = new LinkedHashMap<>();
    private PageState pageState;

    public MainView(String username, Map<String, Page> sections, SettingsView settings) {
        HBox tabStrip = row();
        tabStrip.setAlignment(Pos.CENTER);
        sections.forEach((name, page) -> {
            ToggleButton tab = new ToggleButton(name);
            tab.getStyleClass().add("pill-tab");
            tab.setToggleGroup(tabs);
            tab.setOnAction(event -> request(page, tab, settings));
            pages.put(tab, page);
            tabStrip.getChildren().add(tab);
        });
        BorderPane header = new BorderPane(tabStrip);
        header.getStyleClass().add("top-bar");
        header.setLeft(label("Обработка документов", "app-title"));
        BorderPane.setAlignment(header.getLeft(), Pos.CENTER_LEFT);
        Label avatar = ReviewUi.avatar(username);
        avatar.getStyleClass().add("account-avatar");
        header.setRight(row(avatar, new Label(username), logout));
        root.setTop(header);

        error.setVisible(false);
        error.managedProperty().bind(error.visibleProperty());
        HBox footer = row(summary, spacer(), error, statusDot, statusText);
        footer.getStyleClass().add("bottom-bar");
        root.setBottom(footer);
        if (settings != null) {
            root.addEventFilter(javafx.scene.input.KeyEvent.KEY_PRESSED, event -> {
                if (root.getCenter() == settings.root()) settings.handleShortcut(event);
            });
        }

        if (pages.isEmpty()) {
            root.setCenter(new StackPane(placeholder("Для вашей роли нет доступных разделов")));
        } else {
            var first = pages.entrySet().iterator().next();
            show(first.getValue(), first.getKey());
        }
    }

    private void request(Page page, ToggleButton tab, SettingsView settings) {
        if (root.getCenter() == page.root()) {
            tabs.selectToggle(tab);
            return;
        }
        if (settings != null && root.getCenter() == settings.root() && settings.isDirty()) {
            pages.forEach((button, candidate) -> {
                if (candidate.root() == settings.root()) tabs.selectToggle(button);
            });
            settings.confirmLeave(() -> show(page, tab));
        } else {
            show(page, tab);
        }
    }

    public void show(String name) {
        pages.forEach((tab, page) -> {
            if (tab.getText().equals(name)) show(page, tab);
        });
    }

    private void show(Page page, ToggleButton tab) {
        tabs.selectToggle(tab);
        root.setCenter(page.root());
        summary.textProperty().unbind();
        statusText.textProperty().unbind();
        if (pageState != null) pageState.tone().removeListener(toneListener);
        pageState = page.state();
        summary.textProperty().bind(pageState.summary());
        statusText.textProperty().bind(pageState.status());
        pageState.tone().addListener(toneListener);
        setTone(pageState.tone().get());
    }

    private final javafx.beans.value.ChangeListener<String> toneListener = (obs, old, tone) -> setTone(tone);

    private void setTone(String tone) {
        statusDot.getStyleClass().setAll("label", "status-dot", tone);
        statusText.getStyleClass().setAll("label", "meta", "status-text", tone);
    }

    public Parent root() { return root; }
    public void onLogout(Runnable handler) { logout.setOnAction(e -> handler.run()); }
    public void setBusy(boolean busy) { logout.setDisable(busy); }
    public void showError(String message) { error.setText(message); error.setVisible(true); }
}
