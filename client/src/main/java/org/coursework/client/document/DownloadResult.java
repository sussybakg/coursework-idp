package org.coursework.client.document;

/** Результат скачивания: либо содержимое файла, либо сообщение об ошибке. */
public record DownloadResult(boolean success, String message, String metadata, byte[] content) {

    static DownloadResult failure(String message) {
        return new DownloadResult(false, message, null, null);
    }
}
