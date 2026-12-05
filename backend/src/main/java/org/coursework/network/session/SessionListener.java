package org.coursework.network.session;

import java.util.Set;

public interface SessionListener {
	default Set<Long> activeUserIds() {
		return Set.of();
	}

	void onSessionClose(Session session);

	void invalidateUserSessions(long userId);
}
