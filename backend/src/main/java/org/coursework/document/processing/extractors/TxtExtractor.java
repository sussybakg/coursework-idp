package org.coursework.document.processing.extractors;

import java.nio.charset.Charset;

public class TxtExtractor implements TextExtractor {
    private final Charset charset;
    public TxtExtractor(Charset charset) {
        this.charset = charset;
    }
    @Override
    public String extract(byte[] content) {
        return new String(content, charset);
    }
}
