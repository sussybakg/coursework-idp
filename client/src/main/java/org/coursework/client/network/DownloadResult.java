package org.coursework.client.network;

public record DownloadResult(boolean success, String message, String metadata, byte[] content) {
    public static DownloadResult failure(String message) {
        return new DownloadResult(false, message, null, null);
    }
}
