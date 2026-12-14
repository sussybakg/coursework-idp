package org.coursework.model.dto.user;

public record UserDTO(long id, String username, String role, Boolean active, String lastLogin) {
	public UserDTO(long id, String username, String role) {
		this(id, username, role, null, null);
	}

	public UserDTO withActive(boolean active) {
		return new UserDTO(id, username, role, active, lastLogin);
	}

}
