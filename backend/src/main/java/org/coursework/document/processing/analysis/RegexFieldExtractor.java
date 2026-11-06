package org.coursework.document.processing.analysis;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;

public class RegexFieldExtractor implements FieldExtractor {
    private final List<FieldRule> rules;

    public RegexFieldExtractor(List<FieldRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public static RegexFieldExtractor withStandardRules() {
        return new RegexFieldExtractor(StandardRules.all());
    }

    @Override
    public List<ExtractedField> extract(String text) {
        if (text == null || text.isBlank()) return List.of();
        Set<ExtractedField> found = new LinkedHashSet<>();
        for (FieldRule rule : rules) {
            Matcher m = rule.pattern().matcher(text);
            while (m.find()) {
                String value = rule.normalizer().apply(m);
                if (value != null) found.add(new ExtractedField(rule.type(), value));
            }
        }
        return List.copyOf(found);
    }
}
