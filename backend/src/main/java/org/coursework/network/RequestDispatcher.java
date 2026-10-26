package org.coursework.network;

import org.coursework.mapper.UserMapper;
import org.coursework.user.User;
import org.coursework.user.UserController;

public class RequestDispatcher {
    private final UserController userController;
    private final UserMapper userMapper;

    public RequestDispatcher() {
        this.userController = new UserController();
        this.userMapper = new UserMapper();
    }

    public DispatchResult dispatch(Request request, Session session) {
        Operation operation = request.getOperation();

        return switch (operation) {
            case LOGIN -> wrap(, false);
            case REGISTER -> wrap(userController.register(request), false);
            case DISCONNECT -> wrap(new Response(request.getId(), true, "Соединение успешно разорвано", null), true);

            default -> wrap(new Response(request.getId(), false, "Неизвестная операция", null), false);
        };

    }
    private boolean isAdmin(Operation operation){
        return false;
    }

    private DispatchResult wrap(Response response, boolean closeConnection) {
        return new DispatchResult(response, closeConnection);
    }

    private DispatchResult handleLogin(Request request, Session session) {
        Response response = userController.login(request);
        if(response.isSuccess()){
            session.setCurrentUser(userMapper.readPrincipal(request));
        }
    }

}
