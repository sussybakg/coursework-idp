package org.coursework.client.document;

import org.coursework.client.user.OperationResult;

import java.nio.file.Path;

public interface DocumentApi {
    OperationResult upload(Path file);
}
