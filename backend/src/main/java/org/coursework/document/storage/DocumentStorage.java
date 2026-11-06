package org.coursework.document.storage;

public interface DocumentStorage {
    String save(byte[] content);
    byte[] read(String key);
    void delete(String key);
}
