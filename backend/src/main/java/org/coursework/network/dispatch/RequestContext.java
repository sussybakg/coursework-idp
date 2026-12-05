package org.coursework.network.dispatch;

import java.util.Set;
import org.coursework.model.dto.user.Principal;

public record RequestContext(Principal principal, Set<Long> activeUserIds) {
	public RequestContext(Principal principal) {
		this(principal, principal == null ? Set.of() : Set.of(principal.id()));
	}

	public boolean isAuthenticated() {
		return principal != null;
	}

	public static RequestContext from(Principal principal) {
		return new RequestContext(principal);
	}
}
