package org.coursework.network.dispatch;

import org.coursework.network.protocol.Response;
import org.coursework.network.session.SessionChange;

public record DispatchResult(Response response, SessionChange sessionChange) {
}
