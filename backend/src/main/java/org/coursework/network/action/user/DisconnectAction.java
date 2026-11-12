package org.coursework.network.action.user;

import lombok.extern.log4j.Log4j2;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.Request;
import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;
import org.coursework.security.Permission;

@Log4j2
public class DisconnectAction implements Action {
	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		log.info("Соединение с клиентом успешно разорвано");
		return new DispatchResult(new Response(request.getId(), true, "Соединение успешно разорвано", null), new SessionChange.Close());
	}

	@Override
	public Permission getPermission() {
		return Permission.LOGIN_LOGOUT_DISCONNECT;
	}
}
