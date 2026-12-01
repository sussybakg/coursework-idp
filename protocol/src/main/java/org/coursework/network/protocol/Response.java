package org.coursework.network.protocol;

import java.io.Serial;
import java.io.Serializable;

public record Response(long id, boolean success, String message, String data, byte[] payload) implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    public Response(long id, boolean success, String message, String data) {
        this(id, success, message, data, null);
    }
}
