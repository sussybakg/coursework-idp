package org.coursework.client.network;

import java.util.EnumSet;
import java.util.Set;

import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Response;

public class ReconnectingConnection implements Connection {
    private static final Set<Operation> SAFE_TO_REPEAT = EnumSet.of(
            Operation.GET_DOCUMENT_LIST, Operation.DOWNLOAD_DOCUMENT, Operation.FIND_DUPLICATES,
            Operation.CLASSIFY, Operation.EXTRACT_TEXT, Operation.SUMMARIZE, Operation.EXTRACT_VALUES,
            Operation.GET_DOCUMENT_STATUS, Operation.GET_REPORT_LIST, Operation.GET_AUDIT_LOG);

    private final Connection delegate;
    private String loginData;

    public ReconnectingConnection(Connection delegate) {
        this.delegate = delegate;
    }

    @Override
    public synchronized Response send(Operation operation, String data, byte[] payload) {
        try {
            Response response = delegate.send(operation, data, payload);
            remember(operation, data, response);
            return response;
        } catch (ConnectionException lost) {
            if (loginData == null || operation == Operation.LOGIN || operation == Operation.LOGOUT
                    || operation == Operation.DISCONNECT) {
                throw lost;
            }
            restoreSession(lost);
            if (!SAFE_TO_REPEAT.contains(operation)) {
                throw new SessionRestoredException("Соединение было потеряно и восстановлено. Повторите операцию");
            }
            return delegate.send(operation, data, payload);
        }
    }

    private void restoreSession(ConnectionException lost) {
        Response login;
        try {
            login = delegate.send(Operation.LOGIN, loginData, null);
        } catch (ConnectionException e) {
            loginData = null;
            throw lost;
        }
        if (!login.success()) {
            loginData = null;
            throw new ConnectionException("Соединение потеряно, сессия не восстановлена", lost);
        }
    }

    private void remember(Operation operation, String data, Response response) {
        if (operation == Operation.LOGIN && response.success()) {
            loginData = data;
        } else if ((operation == Operation.LOGOUT || operation == Operation.DISCONNECT) && response.success()) {
            loginData = null;
        }
    }

    @Override
    public boolean isConnected() {
        return delegate.isConnected();
    }

    @Override
    public synchronized void close() {
        loginData = null;
        delegate.close();
    }
}
