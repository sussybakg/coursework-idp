package org.coursework.client.ui.documents;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import javafx.scene.image.Image;
import org.coursework.client.document.DocumentApi;
import org.coursework.client.document.DocumentInfo;
import org.coursework.client.network.ConnectionException;
import org.coursework.client.ui.common.ReviewFiles;

record DocumentPreview(Mode mode, String text, Image image, boolean limited, String error) {
    enum Mode { TEXT, IMAGE, PLACEHOLDER, ERROR }
    private static final int LIMIT = 2 * 1024 * 1024;
    private static final Set<String> TEXT = Set.of(
            "txt", "md", "csv", "tsv", "log", "json", "jsonl", "xml", "html", "htm", "css", "js",
            "mjs", "ts", "tsx", "jsx", "java", "kt", "kts", "py", "rb", "php", "c", "cpp", "h",
            "hpp", "cs", "go", "rs", "sql", "yaml", "yml", "ini", "toml", "sh", "ps1", "bat",
            "properties", "conf", "cfg", "tex", "swift", "r", "dart", "vue", "svelte", "gradle");
    private static final int MAX_IMAGE_SIDE = 2048;
    private static final Set<String> IMAGES = Set.of("png", "jpg", "jpeg", "gif");

    static DocumentPreview load(DocumentInfo document, DocumentApi api) {
        String extension = ReviewFiles.extension(document.filename());
        Path local = api.localPath(document.storageKey());
        try {
            if (local != null && !Files.isRegularFile(local)) throw new IOException("Файл перемещён или удалён.");
            if (!TEXT.contains(extension) && !IMAGES.contains(extension) && !extension.equals("docx")) {
                return placeholder();
            }
            try (InputStream input = open(document, api, local)) {
                if (IMAGES.contains(extension)) {
                    Image image = new Image(input, MAX_IMAGE_SIDE, MAX_IMAGE_SIDE, true, true);
                    if (image.isError()) throw new IOException("Изображение повреждено или имеет неверный формат.");
                    return new DocumentPreview(Mode.IMAGE, null, image, false, null);
                }
                byte[] bytes = input.readNBytes(LIMIT + 1);
                boolean limited = bytes.length > LIMIT;
                String decoded = decode(bytes, limited);
                if (extension.equals("docx") && looksBinary(decoded)) return placeholder();
                return new DocumentPreview(Mode.TEXT, decoded, null, limited, null);
            }
        } catch (ConnectionException exception) {
            throw exception;
        } catch (IOException | RuntimeException exception) {
            return new DocumentPreview(Mode.ERROR, null, null, false,
                    exception.getMessage() == null ? "Файл недоступен." : exception.getMessage());
        }
    }

    private static InputStream open(DocumentInfo document, DocumentApi api, Path local) throws IOException {
        if (local != null) return Files.newInputStream(local);
        var result = api.download(document.storageKey());
        if (!result.success()) throw new IOException(result.message());
        return new ByteArrayInputStream(result.content());
    }

    private static String decode(byte[] bytes, boolean limited) {
        int length = Math.min(LIMIT, bytes.length);
        if (length >= 2 && ((bytes[0] == -1 && bytes[1] == -2) || (bytes[0] == -2 && bytes[1] == -1))) {
            return new String(bytes, 0, length, StandardCharsets.UTF_16);
        }
        int offset = length >= 3 && bytes[0] == -17 && bytes[1] == -69 && bytes[2] == -65 ? 3 : 0;
        var decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPLACE)
                .onUnmappableCharacter(CodingErrorAction.REPLACE);
        CharBuffer buffer = CharBuffer.allocate(length - offset);
        decoder.decode(ByteBuffer.wrap(bytes, offset, length - offset), buffer, !limited);
        return buffer.flip().toString();
    }

    private static boolean looksBinary(String text) {
        if (text.startsWith("PK\u0003\u0004")) return true;
        long nonPrinting = text.codePoints().filter(cp -> cp == 0xFFFD
                || Character.isISOControl(cp) && cp != '\r' && cp != '\n' && cp != '\t').count();
        return nonPrinting > text.codePointCount(0, text.length()) * 0.30;
    }

    private static DocumentPreview placeholder() {
        return new DocumentPreview(Mode.PLACEHOLDER, null, null, false, null);
    }
}
