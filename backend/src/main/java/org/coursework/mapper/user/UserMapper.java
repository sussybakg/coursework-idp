package org.coursework.mapper.user;

import lombok.NonNull;
import org.coursework.mapper.JsonSupport;
import org.coursework.model.dto.document.IdDTO;
import org.coursework.model.dto.user.UserCredentials;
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

	public String idToJson(IdDTO idDTO) {
		return json.write(idDTO);
	}
}
