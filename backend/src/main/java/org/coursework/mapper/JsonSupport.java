package org.coursework.mapper;

import org.coursework.exception.request.BadRequestException;
import org.coursework.network.protocol.Request;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

public class JsonSupport {
	private final ObjectMapper mapper = new ObjectMapper();

	public JsonNode readObject(Request request) {
		String data = request.data();
		if (data == null || data.isBlank()) {
			throw new BadRequestException("Пустое тело запроса");
		}
		try {
			JsonNode node = mapper.readTree(data);
			if (node == null || !node.isObject()) {
				throw new BadRequestException("Тело запроса должно быть JSON-объектом");
			}
			return node;
		} catch (JacksonException e) {
			throw new BadRequestException("Не удалось разобрать тело запроса", e);
		}
	}

	public String requireString(JsonNode object, String field) {
		JsonNode node = object.get(field);
		if (node == null || node.isNull()) {
			throw new BadRequestException("Не указано поле " + field);
		}
		return node.asString();
	}

	public String optionalString(JsonNode object, String field) {
		JsonNode node = object.get(field);
		if (node == null || node.isNull()) {
			return null;
		}
		String value = node.asString();
		return value.isBlank() ? null : value;
	}

	public boolean requireBoolean(JsonNode object, String field) {
		JsonNode node = object.get(field);
		if (node == null || !node.isBoolean()) {
			throw new BadRequestException("Не указано поле " + field + " (true или false)");
		}
		return node.asBoolean();
	}

	public long requireLong(JsonNode object, String field) {
		JsonNode node = object.get(field);
		if (node == null || !node.isNumber()) {
			throw new BadRequestException("Не указано числовое поле " + field);
		}
		return node.asLong();
	}

	public String peek(Request request, String... fields) {
		String data = request.data();
		if (data == null || data.isBlank()) {
			return null;
		}
		try {
			JsonNode node = mapper.readTree(data);
			if (node == null || !node.isObject()) {
				return null;
			}
			for (String field : fields) {
				JsonNode value = node.get(field);
				if (value != null && !value.isNull() && !value.isContainer()) {
					return value.asString();
				}
			}
			return null;
		} catch (RuntimeException e) {
			return null;
		}
	}

	public <T> T read(String data, Class<T> type) {
		try {
			return mapper.readValue(data, type);
		} catch (JacksonException e) {
			throw new BadRequestException("Не удалось прочитать данные JSON", e);
		}
	}

	public String write(Object value) {
		try {
			return mapper.writeValueAsString(value);
		} catch (JacksonException | NullPointerException e) {
			throw new BadRequestException("Не удалось преобразовать данные в json", e);
		}
	}
}
