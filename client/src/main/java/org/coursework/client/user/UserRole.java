package org.coursework.client.user;

import java.util.List;
import java.util.Map;

public final class UserRole {
    public static final List<String> CODES = List.of("USER", "ANALYST", "SUPERVISOR", "SECURITY_ADMIN", "ADMIN", "GUEST");
    private static final Map<String, String> LABELS = Map.of(
            "USER", "Сотрудник компании",
            "ANALYST", "Аналитик",
            "SUPERVISOR", "Руководитель",
            "SECURITY_ADMIN", "Администратор безопасности",
            "ADMIN", "Администратор системы",
            "GUEST", "Гость");

    private UserRole() {}

    public static String labelOf(String code) {
        return LABELS.getOrDefault(code, code);
    }

    public static String codeOf(String label) {
        return LABELS.entrySet().stream().filter(e -> e.getValue().equals(label)).map(Map.Entry::getKey).findFirst().orElse(label);
    }
}
