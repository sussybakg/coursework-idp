package org.coursework.client.ui.settings;

final class EnvEntry {
    private final EnvFile.Line source;
    private String key;
    private String value;
    private String error = "";

    EnvEntry(EnvFile.Line source) {
        this.source = source;
        key = source == null || source.key() == null ? "" : source.key();
        value = source == null || source.value() == null ? "" : source.value();
    }

    EnvFile.Line source() { return source; }
    String key() { return key; }
    String value() { return value; }
    String error() { return error; }
    void error(String error) { this.error = error; }
    void key(String key) { this.key = key; }
    void value(String value) { this.value = value; }
    boolean isOpaque() { return source != null && source.opaque(); }

    boolean isChanged() {
        return source == null || !isOpaque() && (!key.equals(source.key()) || !value.equals(source.value()));
    }

    boolean isSecret() {
        String name = isOpaque() ? "" : key.toUpperCase(java.util.Locale.ROOT);
        String original = source == null || source.key() == null ? "" : source.key().toUpperCase(java.util.Locale.ROOT);
        return (name + " " + original).matches(".*(KEY|TOKEN|SECRET|PASSWORD|PWD).*");
    }
}
