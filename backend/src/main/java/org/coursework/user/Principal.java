package org.coursework.user;

public record Principal(long id, String username, Role role) {
    public static Principal from(User user){
        return new Principal(user.getId(), user.getUsername(), user.getRole());
    }
}