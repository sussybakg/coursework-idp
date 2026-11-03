package org.coursework.network.session;

import org.coursework.user.dto.Principal;

public sealed interface SessionChange {
    record None() implements SessionChange {}
    record Authenticate(Principal principal) implements SessionChange {}
    record Logout() implements SessionChange {}
    record Close() implements SessionChange {}
}
