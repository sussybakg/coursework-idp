package org.coursework.processing.analysis;

import java.util.regex.Pattern;

final class LabelFinder {

    private static final int MAX_LABEL = 60;
    private static final int MAX_HEADER_LOOKUP = 50;
    private static final Pattern TRAILING = Pattern.compile("[\\s:=\\-–—|.]+$");
    private static final Pattern CELL_SPLIT = Pattern.compile("\\||\\t| {2,}");

    private LabelFinder() {
    }

    static String find(String text, int start, int from) {
        int lineStart = text.lastIndexOf('\n', start - 1) + 1;
        String before = text.substring(Math.max(from, lineStart), start);

        if (before.indexOf('|') >= 0) {
            String header = headerCell(text, lineStart, start);
            if (!header.isEmpty())
                return clip(header);
        }
        String cleaned = TRAILING.matcher(before).replaceAll("");
        if (!cleaned.isBlank()) {
            String[] parts = CELL_SPLIT.split(cleaned);
            return clip(parts[parts.length - 1].strip());
        }
        return clip(lineAbove(text, lineStart)); // подпись строкой выше
    }

    private static String headerCell(String text, int lineStart, int start) {
        int lineEnd = text.indexOf('\n', start);
        if (lineEnd < 0)
            lineEnd = text.length();
        int index = count(text.substring(lineStart, start), '|');
        int cells = count(text.substring(lineStart, lineEnd), '|') + 1;

        int end = lineStart - 1;
        for (int steps = 0; end >= 0 && steps < MAX_HEADER_LOOKUP; steps++) {
            int begin = text.lastIndexOf('\n', end - 1) + 1;
            String line = text.substring(begin, end);
            if (count(line, '|') + 1 == cells && line.chars().noneMatch(Character::isDigit)) {
                String[] row = line.split("\\|", -1);
                return index < row.length ? row[index].strip() : "";
            }
            end = begin - 1;
        }
        return "";
    }

    private static String lineAbove(String text, int lineStart) {
        int end = lineStart - 1;
        while (end >= 0) {
            int begin = text.lastIndexOf('\n', end - 1) + 1;
            String line = text.substring(begin, end).strip();
            if (!line.isEmpty()) {
                boolean label = line.length() <= MAX_LABEL && line.chars().noneMatch(Character::isDigit);
                return label ? TRAILING.matcher(line).replaceAll("") : "";
            }
            end = begin - 1;
        }
        return "";
    }

    private static String clip(String s) {
        return s.length() <= MAX_LABEL ? s : s.substring(s.length() - MAX_LABEL).strip();
    }

    private static int count(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++)
            if (s.charAt(i) == c)
                n++;
        return n;
    }
}