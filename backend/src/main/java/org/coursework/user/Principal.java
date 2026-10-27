package org.coursework.user;

import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

public record Principal(long id, String username, @Enumerated(EnumType.STRING) Role role) {
    public static Principal from(User user){
        return new Principal(user.getId(), user.getUsername(), user.getRole());
    }
}