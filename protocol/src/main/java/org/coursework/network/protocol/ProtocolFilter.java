package org.coursework.network.protocol;

import java.io.ObjectInputFilter;

/** Limits each incoming object, rather than cumulative bytes of a long-lived session. */
public final class ProtocolFilter {
    private ProtocolFilter() {}

    public static ObjectInputFilter requests(long maxPayloadBytes) {
        return filter(Request.class, maxPayloadBytes);
    }

    public static ObjectInputFilter responses() {
        // Independent transport safety ceiling; this is not an upload limit.
        return filter(Response.class, 256L * 1024 * 1024);
    }

    private static ObjectInputFilter filter(Class<?> envelope, long maxPayloadBytes) {
        return info -> {
            if (info.depth() > 8 || info.arrayLength() > maxPayloadBytes)
                return ObjectInputFilter.Status.REJECTED;
            Class<?> type = info.serialClass();
            if (type == null) return ObjectInputFilter.Status.UNDECIDED;
            if (type == envelope || type == byte[].class || type == String.class
                    || envelope == Request.class && (type == Operation.class || type == Enum.class))
                return ObjectInputFilter.Status.ALLOWED;
            return ObjectInputFilter.Status.REJECTED;
        };
    }
}
