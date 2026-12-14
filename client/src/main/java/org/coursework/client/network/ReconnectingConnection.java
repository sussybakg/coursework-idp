package org.coursework.client.network;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;

public class ReconnectingConnection implements Connection {
    private static final Set<Operation> SAFE_TO_REPEAT = EnumSet.of(
            Operation.GET_UPLOAD_LIMIT, Operation.GET_DOCUMENT_LIST, Operation.DOWNLOAD_DOCUMENT, Operation.FIND_DUPLICATES,
            Operation.GET_DOCUMENT_STATISTICS, Operation.GET_DOCUMENT_STATUS, Operation.GET_REPORT_LIST, Operation.GET_AUDIT_LOG,
            Operation.GET_USER_LIST, Operation.GET_OCR_SETTINGS);

    private final Connection delegate;
    private volatile String loginData;
    private volatile boolean aborted;
    private volatile String loginPermissions;

    public ReconnectingConnection(Connection delegate) {
        this.delegate = delegate;
    }

    @Override
    public synchronized Response send(Operation operation, String data, byte[] payload) {
        if (aborted) throw new ConnectionException("Соединение закрыто", null);
        try {
            Response response = delegate.send(operation, data, payload);
            remember(operation, data, response);
            return response;
        } catch (ConnectionException lost) {
            if (aborted || Thread.currentThread().isInterrupted() || operation == Operation.LOGIN || operation == Operation.LOGOUT || operation == Operation.DISCONNECT) {
                close();
                throw lost;
            }
            if (loginData == null) throw lost;
            restoreSession(lost);
            if (!SAFE_TO_REPEAT.contains(operation)) {
                throw new SessionRestoredException(lost.getMessage() + ". Соединение восстановлено; проверьте результат перед повтором операции");
            }
            try {
                return delegate.send(operation, data, payload);
            } catch (ConnectionException retryFailed) {
                close();
                throw retryFailed;
            }
        }
    }

    private void restoreSession(ConnectionException lost) {
        Response login;
        try {
            login = delegate.send(Operation.LOGIN, loginData, null);
        } catch (ConnectionException e) {
            close();
            throw e;
        }
        if (!login.success()) {
            close();
            throw new ConnectionException("Соединение потеряно, сессия не восстановлена", lost);
        }
        if (!Objects.equals(loginPermissions, login.data())) {
            close();
            throw new ConnectionException("Права доступа изменились", lost);
        }
    }

    private void remember(Operation operation, String data, Response response) {
        if (aborted) return;
        if (operation == Operation.LOGIN && response.success()) {
            loginData = data;
            loginPermissions = response.data();
        } else if ((operation == Operation.LOGOUT || operation == Operation.DISCONNECT) && response.success()) {
            loginData = null;
            loginPermissions = null;
        }
    }

    @Override
    public boolean isConnected() {
        return delegate.isConnected();
    }

    @Override
    public void abort() {
        aborted = true;
        loginData = null;
        loginPermissions = null;
        delegate.abort();
    }

    @Override
    public synchronized void close() {
        loginData = null;
        loginPermissions = null;
        delegate.close();
    }
}
