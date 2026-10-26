package org.coursework;

import org.coursework.mapper.UserMapper;
import org.coursework.network.Operation;
import org.coursework.network.Request;
import org.coursework.network.Response;
import org.coursework.user.*;

public class Main {
    public static void main(String[] args) {
        UserController userController = new UserController();
        Request reg_request = new Request(1, Operation.REGISTER, "{\"username\":\"admin\", \"password\":\"adminpass\"}");
        Request log_request = new Request(2, Operation.LOGIN, "{\"username\":\"admin\", \"password\":\"adminpass\"}");

        System.out.println(reg_request.getData());
        Response reg_response = userController.register(reg_request);
        System.out.println(reg_response.getId());
        System.out.println(reg_response.getMessage());
        System.out.println(reg_response.getData());

        Response log_response = userController.login(reg_request);
        System.out.println(log_response.getId());
        System.out.println(log_response.getMessage());
        System.out.println(log_response.getData());
    }
}
