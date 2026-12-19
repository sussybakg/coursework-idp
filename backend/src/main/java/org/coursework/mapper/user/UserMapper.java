package org.coursework.mapper.user;

import java.util.List;

import lombok.NonNull;
import org.coursework.mapper.JsonSupport;
import org.coursework.model.dto.request.IdDTO;
import org.coursework.exception.request.ValidationException;
import org.coursework.model.dto.user.UserCredentials;
import org.coursework.model.dto.user.UserDTO;
import org.coursework.model.enums.user.Role;
import org.coursework.network.protocol.Request;
import tools.jackson.databind.JsonNode;

public class UserMapper {
	private final JsonSupport json;

	public UserMapper(@NonNull JsonSupport json) {
		this.json = json;
	}

	public UserCredentials readCredentials(Request request) {
		JsonNode body = json.readObject(request);
		return new UserCredentials(json.requireString(body, "username"), json.requireString(body, "password"));
	}

	public String readUsername(Request request) {
		return json.requireString(json.readObject(request), "username");
	}

	public Role readRole(Request request, Role defaultRole) {
		String raw = json.optionalString(json.readObject(request), "role");
		if (raw == null) {
			return defaultRole;
		}
		try {
			return Role.valueOf(raw);
		} catch (IllegalArgumentException e) {
			throw new ValidationException("Неизвестная роль: " + raw);
		}
	}

	public String readNewUsername(Request request) {
		return json.optionalString(json.readObject(request), "newUsername");
	}

	public String readPassword(Request request) {
		return json.optionalString(json.readObject(request), "password");
	}

	public static UserDTO toDto(org.coursework.model.entity.user.User user) {
		return new UserDTO(user.getId(), user.getUsername(), user.getRole().name(), null,
		    user.getLastLogin() == null ? null : user.getLastLogin().toString());
	}

	public String usersToJson(List<UserDTO> users) {
		return json.write(users);
	}

	public String idToJson(IdDTO idDTO) {
		return json.write(idDTO);
	}
}
