package org.coursework.processing.analysis.fields;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class UnpCheckerTest {
	@Test
	void acceptsValidControlDigit() {
		assertTrue(UnpChecker.isValid("200988541"));
	}

	@Test
	void rejectsWrongControlDigitAndInvalidFormat() {
		assertFalse(UnpChecker.isValid("200988542"));
		assertFalse(UnpChecker.isValid("20098854"));
		assertFalse(UnpChecker.isValid("2009885410"));
		assertFalse(UnpChecker.isValid("20098854A"));
		assertFalse(UnpChecker.isValid(null));
	}

	@Test
	void validatesRawAndExtractedCandidates() {
		var extractor = RegexFieldExtractor.withStandardRules();
		String good = "УНП 200988541";
		assertTrue(FieldValidation.check(good, extractor.extract(good)).issues().isEmpty());
		String bad = "УНП 200988542";
		assertEquals(1, FieldValidation.check(bad, extractor.extract(bad)).issues().size());
		String shortValue = "УНП 20098854";
		assertTrue(FieldValidation.check(shortValue, extractor.extract(shortValue)).issues().stream().anyMatch(s -> s.contains("20098854")));
	}
}
