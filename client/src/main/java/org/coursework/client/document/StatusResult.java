package org.coursework.client.document;

public record StatusResult(boolean success, String message, DocumentStatus status) {
    public static StatusResult failure(String message) {
        return new StatusResult(false, message, null);
    }
}
