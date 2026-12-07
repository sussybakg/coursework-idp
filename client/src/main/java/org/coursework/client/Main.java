package org.coursework.client;

import javafx.application.Application;
import javafx.stage.Stage;
import org.coursework.client.audit.RemoteAuditApi;
import org.coursework.client.config.ClientConfig;
import org.coursework.client.document.DocumentApi;
import org.coursework.client.document.RemoteDocumentApi;
import org.coursework.client.network.Connection;
import org.coursework.client.network.ReconnectingConnection;
import org.coursework.client.network.SocketConnection;
import org.coursework.client.ocr.RemoteOcrSettingsApi;
import org.coursework.client.report.RemoteReportApi;
import org.coursework.client.ui.async.BackgroundExecutor;
import org.coursework.client.ui.navigation.StageNavigator;
import org.coursework.client.user.RemoteUserApi;
import org.coursework.client.user.UserApi;

public class Main extends Application {
    private Connection connection;
    private UserApi userApi;
    private BackgroundExecutor executor;

    @Override
    public void start(Stage stage) {
        ClientConfig config = ClientConfig.load();
        connection = new ReconnectingConnection(new SocketConnection(config.host(), config.port(),
                config.connectTimeoutMs(), config.readTimeoutMs()));
        userApi = new RemoteUserApi(connection);
        DocumentApi documents = new RemoteDocumentApi(connection, config.maxFileBytes());
        executor = new BackgroundExecutor();
        StageNavigator navigator = new StageNavigator(stage, userApi, documents, new RemoteReportApi(connection),
                new RemoteAuditApi(connection), new RemoteOcrSettingsApi(connection), executor);
        stage.setTitle("Обработка документов");
        navigator.showLogin(null);
        stage.show();
    }

    @Override
    public void stop() {
        if (executor != null) executor.shutdown();
        if (userApi != null) userApi.disconnect();
        if (connection != null) connection.close();
    }
}
