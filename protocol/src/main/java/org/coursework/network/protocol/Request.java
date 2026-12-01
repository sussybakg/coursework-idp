package org.coursework.network.protocol;

import java.io.Serial;
import java.io.Serializable;

public record Request(long id, Operation operation, String data, byte[] payload) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public Request(long id, Operation operation, String data) {
        this(id, operation, data, null);
    }
}
