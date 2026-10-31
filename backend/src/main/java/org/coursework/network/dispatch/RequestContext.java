package org.coursework.network.dispatch;

import org.coursework.user.Principal;

public record RequestContext (Principal principal) {
    public boolean isAuthenticated() {
        return principal != null;
    }
    public static RequestContext from(Principal principal) {
        return new RequestContext(principal);
    }
}
