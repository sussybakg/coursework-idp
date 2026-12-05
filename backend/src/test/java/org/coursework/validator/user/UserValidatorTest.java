package org.coursework.validator.user;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.coursework.exception.request.ValidationException;
import org.coursework.model.dto.user.UserCredentials;
import org.junit.jupiter.api.Test;

class UserValidatorTest {
	private final UserValidator validator = new UserValidator();

	@Test
	void correctCredentialsPass() {
		assertDoesNotThrow(() -> validator.validate(new UserCredentials("user_01", "secret1")));
	}

	@Test
	void nullCredentialsAreRejected() {
		assertThrows(ValidationException.class, () -> validator.validate(null));
	}

	@Test
	void usernameLengthIsChecked() {
		assertThrows(ValidationException.class, () -> validator.validateUsername("abc"));
		assertThrows(ValidationException.class, () -> validator.validateUsername("a".repeat(25)));
		assertThrows(ValidationException.class, () -> validator.validateUsername(null));
	}

	@Test
	void usernameAllowsOnlyLatinDigitsAndSymbols() {
		assertThrows(ValidationException.class, () -> validator.validateUsername("имя_пользователя"));
		assertThrows(ValidationException.class, () -> validator.validateUsername("user name"));
		assertDoesNotThrow(() -> validator.validateUsername("User_1.2-3"));
	}

	@Test
	void passwordRulesAreChecked() {
		assertThrows(ValidationException.class, () -> validator.validatePassword("abc"));
		assertThrows(ValidationException.class, () -> validator.validatePassword("with space"));
		assertThrows(ValidationException.class, () -> validator.validatePassword("tab\tchar"));
		assertThrows(ValidationException.class, () -> validator.validatePassword(null));
		assertDoesNotThrow(() -> validator.validatePassword("strong-pass"));
	}

	@Test
	void loginCheckIsLighterThanRegistration() {
		assertDoesNotThrow(() -> validator.validateLogin(new UserCredentials("abc", "x")));
		assertThrows(ValidationException.class, () -> validator.validateLogin(new UserCredentials("a".repeat(25), "x")));
	}
}
