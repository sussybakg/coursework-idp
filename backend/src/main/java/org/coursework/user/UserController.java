package org.coursework.user;

import org.coursework.mapper.UserMapper;
import org.coursework.network.Request;
import org.coursework.network.Response;
import tools.jackson.core.JacksonException;

public class UserController {
    private final UserService userService;
    private final UserMapper userMapper;

    public UserController() {
        this.userService = new UserService(UserRepository.getInstance());
        this.userMapper = new UserMapper();
    }

    public Response login(Request request) {
        try {
            UserCredentials credentials = userMapper.readCredentials(request);
            if (userService.check(credentials.getUsername(), credentials.getPassword())) {
                return new Response(request.getId(),
                        true,
                        "Успешный логин",
                        null);
            }
            return new Response(request.getId(),
                    false,
                    "Не удалось войти: неверный логин или пароль",
                    null);
        } catch (JacksonException e) {
            return new Response(request.getId(),
                    false,
                    "Не удалось войти: неверный формат запроса",
                    null);
        }
    }

    public Response register(Request request){
        try {
            UserCredentials credentials = userMapper.readCredentials(request);
            if (userService.findByUsername(credentials.getUsername()).isPresent()) {
                return new Response(request.getId(),
                        false,
                        "Не удалось зарегистрироваться: имя пользователя занято",
                        null);
            }
            User user = userService.save(credentials.getUsername(), credentials.getPassword());
            return new Response(
                    request.getId(),
                    true,
                    "Регистрация прошла успешно",
                    user.getId().toString()
            );
        } catch (JacksonException e) {
            return new Response(request.getId(),
                    false,
                    "Не удалось зарегистрироваться: неверный формат запроса",
                    null);
        }
    }
}
