package org.coursework.user.dto;

import org.coursework.user.entity.User;
import org.coursework.user.enums.Role;

public record Principal(long id, String username, Role role) {
    public static Principal from(User user){
        return new Principal(user.getId(), user.getUsername(), user.getRole());
    }
}