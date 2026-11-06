package org.coursework.document.processing.analysis;

import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public record FieldRule(FieldType type, Pattern pattern, Function<Matcher, String> normalizer) {}
