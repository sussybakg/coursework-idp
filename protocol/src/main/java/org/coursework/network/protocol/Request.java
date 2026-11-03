package org.coursework.network.protocol;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Request implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    private long id;
    private Operation operation;
    private String data;
    private byte[] payload;

    public Request(long id, Operation operation, String data) {
        this.id = id;
        this.operation = operation;
        this.data = data;
        this.payload = null;
    }

}
