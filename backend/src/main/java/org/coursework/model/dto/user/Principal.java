package org.coursework.model.dto.user;

import lombok.NonNull;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.user.Role;

public record Principal(long id, String username, Role role) {
	public static Principal from(@NonNull User user) {
		return new Principal(user.getId(), user.getUsername(), user.getRole());
	}
}
