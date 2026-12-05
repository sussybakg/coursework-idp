package org.coursework.util;

import org.mindrot.jbcrypt.BCrypt;

public final class PasswordEncoder {
	private PasswordEncoder() {
	}

	public static String encode(String password) {
		return BCrypt.hashpw(password, BCrypt.gensalt());
	}

	public static boolean check(String password, String hashedPassword) {
		return BCrypt.checkpw(password, hashedPassword);
	}
}
