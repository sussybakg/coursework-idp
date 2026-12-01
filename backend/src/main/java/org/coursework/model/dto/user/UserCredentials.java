package org.coursework.model.dto.user;

public record UserCredentials(String username, String password) {
	@Override
	public String toString() {
		return "UserCredentials[username=" + username + ", password=***]";
	}
}
