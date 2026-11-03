package org.coursework.network.protocol;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Response implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private long id;
    private boolean success;
    private String message;
    private String data;
    private byte[] payload;

    public Response(long id, boolean success, String message, String data) {
        this.id = id;
        this.success = success;
        this.message = message;
        this.data = data;
        this.payload = null;
    }
}
