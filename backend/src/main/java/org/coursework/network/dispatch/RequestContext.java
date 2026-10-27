package org.coursework.network.dispatch;

import org.coursework.user.Principal;

import java.util.Optional;

public record RequestContext (Optional<Principal> principal) {
    public static RequestContext from(Principal principal) {
        return new RequestContext(Optional.ofNullable(principal));
    }
}
