package org.coursework.network.session;

import org.coursework.model.dto.user.Principal;

public sealed interface SessionChange {
	record None() implements SessionChange {
	}

	record Authenticate(Principal principal) implements SessionChange {
	}

	record InvalidateUserSessions(long userId) implements SessionChange {
	}

	record Logout() implements SessionChange {
	}

	record Close() implements SessionChange {
	}
}
