package org.coursework.model.dto.user;

import org.coursework.model.entity.user.User;

public record UserDTO(long id, String username, String role) {
	public static UserDTO from(User user) {
		return new UserDTO(user.getId(), user.getUsername(), user.getRole().name());
	}
}
