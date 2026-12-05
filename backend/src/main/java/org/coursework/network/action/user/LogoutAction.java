package org.coursework.network.action.user;

import lombok.extern.log4j.Log4j2;
import org.coursework.exception.access.UserNotLoggedInException;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;

@Log4j2
public class LogoutAction implements Action {
	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		if (!context.isAuthenticated()) {
			throw new UserNotLoggedInException("Выход из аккаунта не выполнен: пользователь не авторизован");
		}
		log.info("Успешный выход из аккаунта {}", context.principal().username());
		return DispatchResult.withChange(request, "Успешный выход из аккаунта", null, new SessionChange.Logout());
	}

	@Override
	public Permission getPermission() {
		return Permission.LOGIN_LOGOUT_DISCONNECT;
	}
}
