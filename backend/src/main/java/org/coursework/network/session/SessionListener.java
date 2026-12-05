package org.coursework.network.session;

import java.util.Set;
import org.coursework.model.dto.user.Principal;

public interface SessionListener {
	default Set<Long> activeUserIds() {
		return Set.of();
	}

	void onSessionClose(Session session);

	void onUserDelete(Principal principal);
}
