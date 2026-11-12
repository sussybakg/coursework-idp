package org.coursework.validator.user;

import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;
import org.coursework.exception.ValidationException;
import org.coursework.model.dto.user.UserCredentials;

public class UserValidator {
	private static final int USERNAME_MIN = 4, USERNAME_MAX = 24;
	private static final int PASSWORD_MIN = 4, PASSWORD_MAX = 24;
	private static final int BCRYPT_MAX_BYTES = 72;

	private static final Pattern USERNAME = Pattern.compile("^[A-Za-z0-9_.-]+$");

	public void validate(UserCredentials c) {
		if (c == null)
			throw new ValidationException("Пустой запрос");
		validateUsername(c.getUsername());
		validatePassword(c.getPassword());
	}

    public void validateLogin(UserCredentials c) {
        if (c == null)
            throw new ValidationException("Пустой запрос");
        validateUsernameLight(c.getUsername());
        validatePasswordLight(c.getPassword());
    }

	public void validateUsername(String username) {
		if (username == null)
			throw new ValidationException("Логин не указан");
		if (username.length() < USERNAME_MIN || username.length() > USERNAME_MAX)
			throw new ValidationException("Длина логина: от " + USERNAME_MIN + " до " + USERNAME_MAX + " символов");
		if (!USERNAME.matcher(username).matches())
			throw new ValidationException("Логин может содержать только латиницу, цифры и символы _ . -");
	}

    public void validateUsernameLight(String username) {
        if (username == null)
            throw new ValidationException("Логин не указан");
        if (username.length() > USERNAME_MAX)
            throw new ValidationException("Длина логина до " + USERNAME_MAX + " символов");
    }

	public void validatePassword(String password) {
		if (password == null)
			throw new ValidationException("Пароль не указан");
		if (password.length() < PASSWORD_MIN || password.length() > PASSWORD_MAX)
			throw new ValidationException("Длина пароля: от " + PASSWORD_MIN + " до " + PASSWORD_MAX + " символов");
		if (password.chars().anyMatch(ch -> Character.isISOControl(ch) || Character.isWhitespace(ch)))
			throw new ValidationException("Пароль не должен содержать пробелы и управляющие символы");
		if (password.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES)
			throw new ValidationException("Пароль слишком длинный");
	}

    public void validatePasswordLight(String password) {
        if (password == null)
            throw new ValidationException("Пароль не указан");
        if (password.length() > PASSWORD_MAX)
            throw new ValidationException("Длина пароля до " + PASSWORD_MAX + " символов");
    }
}
