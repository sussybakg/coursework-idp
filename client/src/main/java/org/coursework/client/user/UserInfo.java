package org.coursework.client.user;

public record UserInfo(long id, String username, String role) {
    public String roleLabel() {
        return UserRole.labelOf(role);
    }
}
