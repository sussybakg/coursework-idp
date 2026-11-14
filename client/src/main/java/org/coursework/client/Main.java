package org.coursework.client;

import atlantafx.base.theme.CupertinoLight;
import javafx.application.Application;
import javafx.stage.Stage;
import org.coursework.client.config.ClientConfig;
import org.coursework.client.document.DocumentApi;
import org.coursework.client.document.RemoteDocumentApi;
import org.coursework.client.network.Connection;
import org.coursework.client.network.SocketConnection;
import org.coursework.client.ui.BackgroundExecutor;
import org.coursework.client.ui.StageNavigator;
import org.coursework.client.user.RemoteUserApi;
import org.coursework.client.user.UserApi;

/** Точка сборки: создаёт объекты и связывает их. Никакой логики здесь нет. */
public class Main extends Application {
    private Connection connection;
    private UserApi userApi;
    private BackgroundExecutor executor;

    @Override
    public void start(Stage stage) {
        Application.setUserAgentStylesheet(new CupertinoLight().getUserAgentStylesheet());      // только тема, без других средств AtlantaFX
        ClientConfig config = ClientConfig.load();
        connection = new SocketConnection(config.host(), config.port(), config.connectTimeoutMs(), config.readTimeoutMs());
        userApi = new RemoteUserApi(connection);
        DocumentApi documentApi = new RemoteDocumentApi(connection, config.maxFileBytes());
        executor = new BackgroundExecutor();

        StageNavigator navigator = new StageNavigator(stage, userApi, documentApi, executor);
        stage.setTitle("Система обработки документов");
        navigator.showLogin(null);
        stage.show();
    }

    @Override
    public void stop() {
        if (userApi != null) userApi.disconnect();      // корректно закрыть сеанс на сервере
        if (executor != null) executor.shutdown();
        if (connection != null) connection.close();
    }
}
