package org.coursework.client.document;

public record DownloadResult(boolean success, String message, String metadata, byte[] content) {
    static DownloadResult failure(String message) {
        return new DownloadResult(false, message, null, null);
    }
}
