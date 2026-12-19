package org.coursework.client.network;

import java.io.*;
import org.coursework.network.protocol.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProtocolFilterTest {
    private Object read(Object value, ObjectInputFilter filter) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (var out = new ObjectOutputStream(bytes)) { out.writeObject(value); }
        try (var in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            in.setObjectInputFilter(filter);
            return in.readObject();
        }
    }

    @Test void allowsProtocolEnvelopes() throws Exception {
        var request = (Request) read(new Request(1, Operation.UPLOAD_DOCUMENT, "{}", new byte[]{1}), ProtocolFilter.requests(1));
        assertEquals(Operation.UPLOAD_DOCUMENT, request.operation());
        assertArrayEquals(new byte[]{1}, request.payload());
        var response = (Response) read(new Response(1, true, "ok", "{}", new byte[]{2}), ProtocolFilter.responses());
        assertArrayEquals(new byte[]{2}, response.payload());
    }

    @Test void rejectsOversizedArraysAndOtherClasses() {
        assertThrows(InvalidClassException.class, () -> read(new Request(1, Operation.UPLOAD_DOCUMENT, "{}", new byte[2]), ProtocolFilter.requests(1)));
        assertThrows(InvalidClassException.class, () -> read(new java.util.ArrayList<>(), ProtocolFilter.requests(10)));
        assertThrows(InvalidClassException.class, () -> read(new java.util.ArrayList<>(), ProtocolFilter.responses()));
    }
}
