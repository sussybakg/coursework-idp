package org.coursework.network.session;

import org.coursework.model.dto.user.Principal;

public interface SessionListener {
	void onSessionClose(Session session);

	void onUserDelete(Principal principal);
}
