package org.coursework.processing.analysis.fields;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class InnCheckerTest {
	@Test
	void validTenDigitInn() {
		assertTrue(InnChecker.isValid("7707083893"));
	}

	@Test
	void validTwelveDigitInn() {
		assertTrue(InnChecker.isValid("500100732259"));
	}

	@Test
	void wrongControlDigitIsRejected() {
		assertFalse(InnChecker.isValid("7707083894"));
		assertFalse(InnChecker.isValid("500100732250"));
	}

	@Test
	void wrongLengthOrSymbolsAreRejected() {
		assertFalse(InnChecker.isValid("770708389"));
		assertFalse(InnChecker.isValid("77070838931"));
		assertFalse(InnChecker.isValid("77070838ab"));
		assertFalse(InnChecker.isValid(""));
		assertFalse(InnChecker.isValid(null));
	}
}
