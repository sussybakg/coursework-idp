package org.coursework.service.user;

import java.util.Optional;
import lombok.NonNull;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.user.Role;
import org.coursework.repository.user.UserRepository;
import org.coursework.util.PasswordEncoder;

public class UserService {
	private final UserRepository userRepository;
	private static final String DUMMY_HASH = PasswordEncoder.encode("dummy-password");

	public UserService(@NonNull UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	public User save(String username, String password) {
		return userRepository.save(new User(username, PasswordEncoder.encode(password), Role.USER));
	}

	public Optional<User> findByUsername(String username) {
		return userRepository.findByUsername(username);
	}

	public Optional<Principal> authenticate(String username, String password) {
		Optional<User> user = userRepository.findByUsername(username);

		String hash = user.map(User::getHashedPassword).orElse(DUMMY_HASH);
		boolean ok = PasswordEncoder.check(password, hash);
		return user.filter(u -> ok).map(Principal::from);
	}

	public Principal deleteByUsername(String username) {
		return Principal.from(userRepository.deleteByUsername(username));
	}
}
