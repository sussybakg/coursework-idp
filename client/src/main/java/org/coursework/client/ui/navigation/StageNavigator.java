package org.coursework.client.ui.navigation;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javafx.collections.FXCollections;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.text.Font;
import javafx.stage.Screen;
import javafx.stage.Stage;
import org.coursework.client.audit.RemoteAuditApi;
import org.coursework.client.config.ClientConfig;
import org.coursework.client.document.DocumentApi;
import org.coursework.client.ocr.RemoteOcrSettingsApi;
import org.coursework.client.report.ReportApi;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.async.FxScheduler;
import org.coursework.client.ui.audit.AuditLogView;
import org.coursework.client.ui.documents.DocumentsPresenter;
import org.coursework.client.ui.documents.DocumentsView;
import org.coursework.client.ui.login.LoginPresenter;
import org.coursework.client.ui.login.LoginView;
import org.coursework.client.ui.main.MainPresenter;
import org.coursework.client.ui.main.MainView;
import org.coursework.client.ui.reports.ReportsPresenter;
import org.coursework.client.ui.reports.ReportsView;
import org.coursework.client.ui.settings.OcrSettingsDialog;
import org.coursework.client.ui.settings.SettingsView;
import org.coursework.client.ui.users.UserManagementPresenter;
import org.coursework.client.ui.users.UserManagementView;
import org.coursework.client.user.UserApi;

public class StageNavigator implements Navigator {
    private static final String RESOURCES = "/org/coursework/client/";
    private final UserApi userApi;
    private final DocumentApi documentApi;
    private final ReportApi reportApi;
    private final RemoteAuditApi auditApi;
    private final RemoteOcrSettingsApi ocrSettingsApi;
    private final BackgroundExecutor executor;
    private final Scene scene;
    private FxScheduler sessionScheduler;

    public StageNavigator(Stage stage, UserApi userApi, DocumentApi documentApi, ReportApi reportApi,
                          RemoteAuditApi auditApi,
                          RemoteOcrSettingsApi ocrSettingsApi, BackgroundExecutor executor) {
        this.userApi = userApi;
        this.documentApi = documentApi;
        this.reportApi = reportApi;
        this.auditApi = auditApi;
        this.ocrSettingsApi = ocrSettingsApi;
        this.executor = executor;
        installFonts();
        Rectangle2D screen = Screen.getPrimary().getVisualBounds();
        scene = new Scene(new StackPane(), Math.min(1400, screen.getWidth() - 24), Math.min(800, screen.getHeight() - 48));
        scene.getStylesheets().add(StageNavigator.class.getResource(RESOURCES + "review.css").toExternalForm());
        stage.setMinWidth(Math.min(1040, screen.getWidth()));
        stage.setMinHeight(Math.min(600, screen.getHeight()));
        stage.setScene(scene);
    }

    @Override
    public void cancelSessionWork() {
        if (sessionScheduler != null) sessionScheduler.cancelAll();
        executor.cancelPending();
    }

    @Override
    public void showLogin(String message) {
        cancelSessionWork();
        sessionScheduler = null;
        LoginView view = new LoginView();
        new LoginPresenter(view, userApi, executor, this);
        if (message != null) view.showInfo(message);
        scene.setRoot(view.root());
    }

    @Override
    public void showMain(String username, Set<String> permissions) {
        executor.cancelPending();
        if (sessionScheduler != null) sessionScheduler.cancelAll();
        sessionScheduler = new FxScheduler();
        Map<String, MainView.Page> pages = new LinkedHashMap<>();
        boolean canRead = permissions.contains("DOCUMENT_READ");
        DocumentsView documents = canRead ? new DocumentsView(permissions) : null;
        if (documents != null) pages.put("Документы", new MainView.Page(documents.root(), documents.state()));
        ReportsView reports = permissions.contains("REPORT_MANAGE")
                ? new ReportsView(documents == null ? FXCollections.emptyObservableList() : documents.documents())
                : null;
        ReportsPresenter reportsPresenter = reports == null ? null : new ReportsPresenter(reports, reportApi, executor, this);
        if (reports != null) pages.put("Отчёты", new MainView.Page(reports.root(), reports.state()));

        if (permissions.contains("USER_MANAGE")) {
            UserManagementView users = new UserManagementView(permissions.contains("DOCUMENT_READ"));
            new UserManagementPresenter(users, userApi, executor, this);
            pages.put("Пользователи", new MainView.Page(users.root(), users.state()));
        }

        if (permissions.contains("AUDIT_READ")) {
            AuditLogView audit = new AuditLogView(auditApi, executor, this);
            pages.put("Журнал", new MainView.Page(audit.root(), audit.state()));
        }

        SettingsView settings = null;
        {
            settings = new SettingsView(ClientConfig.envPath(), permissions.contains("OCR_SETTINGS_MANAGE"));
            SettingsView settingsView = settings;
            settings.onOcrSettings(() -> new OcrSettingsDialog(ocrSettingsApi, executor, this).show(settingsView.root()));
            pages.put("Настройки", new MainView.Page(settings.root(), settings.state()));
        }
        MainView main = new MainView(username, pages, settings);
        new MainPresenter(main, userApi, executor, this);
        if (documents != null) {
            DocumentsPresenter documentsPresenter = new DocumentsPresenter(
                    documents, documentApi, executor, sessionScheduler, this, permissions,
                    (document, ocr) -> {
                        if (reportsPresenter == null) return;
                        main.show("Отчёты");
                        reportsPresenter.createFor(document, ocr);
                    });
            if (reportsPresenter != null && permissions.contains("DOCUMENT_ANALYSIS")) {
                reportsPresenter.onCreated(documentsPresenter::reloadMetadata);
                reports.onCreate(document -> {
                    main.show("Документы");
                    documentsPresenter.createSelectedReport(document);
                });
            }
        }
        scene.setRoot(main.root());
    }

    private static void installFonts() {
        for (String file : List.of("LINESeedJP-Regular.ttf", "LINESeedJP-Bold.ttf")) {
            var url = StageNavigator.class.getResource(RESOURCES + "fonts/" + file);
            if (url != null) Font.loadFont(url.toExternalForm(), 14);
        }
    }
}
