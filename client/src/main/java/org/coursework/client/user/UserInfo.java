package org.coursework.client.user;

public record UserInfo(long id, String username, String role, Boolean active, String lastLogin) {
    public UserInfo(long id, String username, String role) {
        this(id, username, role, null, null);
    }
    public String roleLabel() {
        return UserRole.labelOf(role);
    }
}
