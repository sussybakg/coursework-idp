package org.coursework.mapper;

import org.coursework.user.Principal;
import org.coursework.user.Role;
import org.coursework.user.UserCredentials;
import org.coursework.network.Request;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

public class UserMapper {
    private final ObjectMapper mapper = new ObjectMapper();

    public UserCredentials readCredentials(Request request) throws JacksonException {
        String username = mapper.readTree(request.getData()).get("username").asString();
        String password = mapper.readTree(request.getData()).get("password").asString();
        return new UserCredentials(username, password);
    }
    public Principal readPrincipal(Request request) throws JacksonException {
        Integer id = mapper.readTree(request.getData()).get("id").asInt();
        String username = mapper.readTree(request.getData()).get("username").asString();
        Role role = Role.valueOf(mapper.readTree(request.getData()).get("role").asString());
        return new Principal(id, username, role);
    }
}
