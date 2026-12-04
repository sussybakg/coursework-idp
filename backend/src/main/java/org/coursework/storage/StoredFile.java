package org.coursework.storage;

import java.time.Instant;

public record StoredFile(String key, Instant lastModified, long sizeBytes) {
}
