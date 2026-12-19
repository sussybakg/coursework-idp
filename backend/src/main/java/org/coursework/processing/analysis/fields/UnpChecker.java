package org.coursework.processing.analysis.fields;

import java.util.regex.Pattern;

/** Checks the nine-digit UNP used by Belarusian organizations and sole proprietors. */
final class UnpChecker {
	private static final int[] WEIGHTS = {29, 23, 19, 17, 13, 7, 5, 3};
	static final Pattern CANDIDATE = Pattern.compile("(?iuU)(?<![\\p{L}\\p{N}])УНП[\\h:№–—-]{0,12}([0-9][\\p{L}\\p{N}]*)");

	private UnpChecker() {
	}

	static boolean isValid(String unp) {
		if (unp == null || !unp.matches("[0-9]{9}"))
			return false;
		int sum = 0;
		for (int i = 0; i < WEIGHTS.length; i++)
			sum += (unp.charAt(i) - '0') * WEIGHTS[i];
		return sum % 11 == unp.charAt(8) - '0';
	}
}
