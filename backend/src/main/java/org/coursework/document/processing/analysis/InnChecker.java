package org.coursework.document.processing.analysis;

public class InnChecker {
    private InnChecker() {}

    private static final int[] W10 = {2, 4, 10, 3, 5, 9, 4, 6, 8};
    private static final int[] W12_FIRST = {7, 2, 4, 10, 3, 5, 9, 4, 6, 8};
    private static final int[] W12_SECOND = {3, 7, 2, 4, 10, 3, 5, 9, 4, 6, 8};

    static boolean isValid(String inn) {
        if (inn == null || !inn.matches("\\d{10}|\\d{12}")) return false;
        if (inn.length() == 10) {
            return digit(inn, 9) == control(inn, W10);
        }
        return digit(inn, 10) == control(inn, W12_FIRST) && digit(inn, 11) == control(inn, W12_SECOND);
    }

    private static int control(String inn, int[] weights) {
        int sum = 0;
        for (int i = 0; i < weights.length; i++) sum += weights[i] * digit(inn, i);
        return sum % 11 % 10;
    }

    private static int digit(String s, int i) { return s.charAt(i) - '0'; }
}
