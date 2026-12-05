package org.coursework.client.ui.settings;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class EnvFile {
    static final Pattern KEY = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern ASSIGNMENT = Pattern.compile(
            "^(\\h*(?:export\\h+)?)([A-Za-z_][A-Za-z0-9_]*)(\\h*=\\h*)(.*)$");
    private static final Pattern LINES = Pattern.compile("([^\\r\\n]*)(\\r\\n|\\n|\\r|\\z)");
    private static final Pattern INLINE_COMMENT = Pattern.compile("\\h+#");
    private final Path path;
    private Snapshot snapshot;

    record Line(String body, String ending, String prefix, String key, String separator,
                String value, String suffix, boolean opaque) {
        boolean visible() { return key != null || opaque; }
    }

    private record Snapshot(byte[] bytes, boolean bom, List<Line> lines, String newline) {}

    EnvFile(Path path) { this.path = path; }
    Path path() { return path; }
    boolean exists() { return snapshot != null && snapshot.bytes() != null; }

    List<Line> load() throws IOException {
        Snapshot loaded;
        try {
            byte[] bytes = Files.readAllBytes(path);
            String content = StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes)).toString();
            boolean bom = content.startsWith("\uFEFF");
            if (bom) content = content.substring(1);
            Matcher matcher = LINES.matcher(content);
            List<Line> lines = new ArrayList<>();
            String newline = null;
            while (matcher.find() && !matcher.group().isEmpty()) {
                String ending = matcher.group(2);
                if (newline == null && !ending.isEmpty()) newline = ending;
                lines.add(parse(matcher.group(1), ending));
            }
            loaded = new Snapshot(bytes, bom, List.copyOf(lines), newline == null ? System.lineSeparator() : newline);
        } catch (NoSuchFileException ignored) {
            loaded = new Snapshot(null, false, List.of(), System.lineSeparator());
        }
        snapshot = loaded;
        return snapshot.lines();
    }

    List<Line> save(List<EnvEntry> entries) throws IOException {
        if (snapshot == null) throw new IOException("Сначала загрузите файл.");
        Path temporary = Files.createTempFile(path.getParent(), ".env-", ".tmp");
        try {
            Files.writeString(temporary, render(entries), StandardCharsets.UTF_8);
            byte[] current;
            try {
                current = Files.readAllBytes(path);
                if (Files.getFileAttributeView(path, PosixFileAttributeView.class) != null) {
                    Files.setPosixFilePermissions(temporary, Files.getPosixFilePermissions(path));
                }
            } catch (NoSuchFileException ignored) {
                current = null;
            }
            if (!Arrays.equals(snapshot.bytes(), current)) {
                throw new IOException("Файл изменился на диске. Отмените правки, чтобы перечитать его.");
            }
            Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
        return load();
    }

    private String render(List<EnvEntry> entries) {
        var retained = new java.util.IdentityHashMap<Line, EnvEntry>();
        for (EnvEntry entry : entries) {
            if (entry.source() != null) retained.put(entry.source(), entry);
        }
        StringBuilder text = new StringBuilder(snapshot.bom() ? "\uFEFF" : "");
        for (Line line : snapshot.lines()) {
            EnvEntry entry = retained.get(line);
            if (!line.visible() || entry != null && !entry.isChanged()) {
                text.append(line.body()).append(line.ending());
            } else if (entry != null) {
                text.append(line.prefix()).append(entry.key());
                if (line.value().equals(entry.value())) {
                    Matcher assignment = ASSIGNMENT.matcher(line.body());
                    if (assignment.matches()) text.append(assignment.group(3)).append(assignment.group(4));
                } else {
                    text.append(line.separator()).append(encode(entry.value()));
                    if (line.suffix().startsWith("#")) text.append(' ');
                    text.append(line.suffix());
                }
                text.append(line.ending());
            }
        }
        for (EnvEntry entry : entries) {
            if (entry.source() != null) continue;
            if (text.length() > (snapshot.bom() ? 1 : 0)) {
                char last = text.charAt(text.length() - 1);
                if (last != '\r' && last != '\n') text.append(snapshot.newline());
            }
            text.append(entry.key()).append('=').append(encode(entry.value())).append(snapshot.newline());
        }
        return text.toString();
    }

    private static Line parse(String body, String ending) {
        String stripped = body.stripLeading();
        if (stripped.isBlank() || stripped.startsWith("#")) return raw(body, ending, false);
        Matcher matcher = ASSIGNMENT.matcher(body);
        if (!matcher.matches()) return raw(body, ending, true);

        String valuePart = matcher.group(4);
        String separator = matcher.group(3);
        String decoded;
        String suffix;
        if (valuePart.startsWith("\"") || valuePart.startsWith("'")) {
            char quote = valuePart.charAt(0);
            int end = closingQuote(valuePart, quote);
            if (end < 0) return raw(body, ending, true);
            decoded = decode(valuePart.substring(1, end), quote);
            suffix = valuePart.substring(end + 1);
            if (!suffix.isBlank() && !suffix.stripLeading().startsWith("#")) return raw(body, ending, true);
        } else {
            Matcher comment = INLINE_COMMENT.matcher(valuePart);
            int end = comment.find() ? comment.start() : valuePart.length();
            if (valuePart.startsWith("#") && !separator.endsWith("=")) {
                end = 0;
                int equals = separator.indexOf('=');
                valuePart = separator.substring(equals + 1) + valuePart;
                separator = separator.substring(0, equals + 1);
            }
            decoded = decode(valuePart.substring(0, end).stripTrailing(), '\0');
            suffix = valuePart.substring(valuePart.substring(0, end).stripTrailing().length());
        }
        return new Line(body, ending, matcher.group(1), matcher.group(2), separator, decoded, suffix, false);
    }

    private static Line raw(String body, String ending, boolean opaque) {
        return new Line(body, ending, null, null, null, null, null, opaque);
    }

    private static int closingQuote(String value, char quote) {
        for (int i = 1; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch == '\\') i++;
            else if (ch == quote) return i;
        }
        return -1;
    }

    private static String decode(String value, char quote) {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch == '\\' && i + 1 < value.length()) {
                char next = value.charAt(i + 1);
                if (next == '\\' || next == quote || quote != '\'' && (next == 'n' || next == 'r' || next == '"')) {
                    result.append(next == 'n' ? '\n' : next == 'r' ? '\r' : next);
                    i++;
                    continue;
                }
            }
            result.append(ch);
        }
        return result.toString();
    }

    private static String encode(String value) {
        if (value.isEmpty() || value.matches("[A-Za-z0-9_./:@%+=,-]+")) return value;
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r") + "\"";
    }
}
