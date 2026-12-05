package org.coursework.client.ui.settings;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EnvFileTest {
    @TempDir Path directory;

    @Test
    void preservesCommentsUnknownLinesMixedEndingsAndUnchangedQuoteStyle() throws IOException {
        Path path = directory.resolve(".env");
        String original = "\uFEFF# comment\r\nFIRST=1\nexport SERVICE_TOKEN = \"first\\nsecond\\\"\"  # keep\r\n"
                + "\ninvalid line with spaces\rLAST='original'";
        Files.writeString(path, original);
        EnvFile file = new EnvFile(path);
        List<EnvEntry> entries = visible(file);
        assertEquals("first\nsecond\"", entries.get(1).value());
        assertTrue(entries.get(1).isSecret());
        assertTrue(entries.get(2).isOpaque());

        entries.get(0).value("2");
        entries.get(1).key("SERVICE_LABEL");
        file.save(entries);
        assertEquals(original.replace("FIRST=1", "FIRST=2").replace("SERVICE_TOKEN", "SERVICE_LABEL"), Files.readString(path));

        entries = visible(file);
        entries.get(1).value("new\n\"value\"");
        entries.remove(2);
        EnvEntry added = new EnvEntry(null);
        added.key("EXTRA");
        entries.add(added);
        file.save(entries);
        assertEquals("\uFEFF# comment\r\nFIRST=2\nexport SERVICE_LABEL = \"new\\n\\\"value\\\"\"  # keep\r\n"
                + "\nLAST='original'\r\nEXTRA=\r\n", Files.readString(path));
    }

    @Test
    void preservesInlineCommentWhenItsValueWasEmptyOrImmediatelyFollowedByComment() throws IOException {
        Path path = directory.resolve(".env");
        Files.writeString(path, "OLD=  # empty\nQUOTED=\"before\"# immediate\n");
        EnvFile file = new EnvFile(path);
        List<EnvEntry> entries = visible(file);
        entries.get(0).key("NEW");
        entries.get(1).value("after");
        file.save(entries);
        assertEquals("NEW=  # empty\nQUOTED=after # immediate\n", Files.readString(path));
        assertEquals("after", visible(file).get(1).value());
    }

    @Test
    void createsMissingFileAndRejectsAnExternalChange() throws IOException {
        Path path = directory.resolve(".env");
        EnvFile file = new EnvFile(path);
        assertTrue(visible(file).isEmpty());
        assertFalse(file.exists());
        EnvEntry entry = new EnvEntry(null);
        entry.key("ENV");
        entry.value("local");
        file.save(List.of(entry));
        assertTrue(file.exists());
        var entries = visible(file);
        entries.get(0).value("updated");
        Files.writeString(path, "ENV=elsewhere");
        assertThrows(IOException.class, () -> file.save(entries));
        assertEquals("ENV=elsewhere", Files.readString(path));
    }

    private static List<EnvEntry> visible(EnvFile file) throws IOException {
        var entries = new ArrayList<EnvEntry>();
        file.load().stream().filter(EnvFile.Line::visible).map(EnvEntry::new).forEach(entries::add);
        return entries;
    }
}
