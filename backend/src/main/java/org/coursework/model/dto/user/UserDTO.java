package org.coursework.model.dto.user;

import org.coursework.model.entity.user.User;

public record UserDTO(long id, String username, String role, Boolean active, String lastLogin) {
	public UserDTO(long id, String username, String role) {
		this(id, username, role, null, null);
	}

	public UserDTO withActive(boolean active) {
		return new UserDTO(id, username, role, active, lastLogin);
	}

	public static UserDTO from(User user) {
		return new UserDTO(user.getId(), user.getUsername(), user.getRole().name(), null,
		    user.getLastLogin() == null ? null : user.getLastLogin().toString());
	}
}
