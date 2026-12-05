package org.coursework.client.user;

import java.util.List;

public record UserListResult(boolean success, String message, List<UserInfo> users) {
}
