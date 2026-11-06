package org.coursework.user.mapper;

import org.coursework.exception.BadRequestException;
import org.coursework.network.protocol.Request;
import org.coursework.user.dto.UserCredentials;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

public class UserMapper {
    private final ObjectMapper mapper;

    public UserMapper() {
        this.mapper = new ObjectMapper();
    }

    public UserCredentials readCredentials(Request request) {
        try {
            String username = mapper.readTree(request.getData()).get("username").asString();
            String password = mapper.readTree(request.getData()).get("password").asString();
            return new UserCredentials(username, password);
        } catch (JacksonException e) {
            throw new BadRequestException("Не удалось извлечь значения полей запроса", e);
        } catch (NullPointerException e) {
            throw new BadRequestException("Не удалось прочитать поля запроса", e);
        }
    }
    public String readUsername(Request request) {
        try {
            return mapper.readTree(request.getData()).get("username").asString();
        } catch (JacksonException e) {
            throw new BadRequestException("Не удалось извлечь значения полей запроса", e);
        } catch (NullPointerException e) {
            throw new BadRequestException("Не удалось прочитать поля запроса", e);
        }
    }
}
