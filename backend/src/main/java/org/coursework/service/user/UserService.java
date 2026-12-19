package org.coursework.service.user;

import java.util.List;
import java.util.Optional;
import lombok.NonNull;
import org.coursework.model.dto.user.Principal;
import org.coursework.model.dto.user.UserDTO;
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
		return save(username, password, Role.USER);
	}

	public User save(String username, String password, Role role) {
		return userRepository.create(username, PasswordEncoder.encode(password), role);
	}

	public List<UserDTO> findAll() {
		return userRepository.findAll().stream().map(org.coursework.mapper.user.UserMapper::toDto).toList();
	}

	public UserDTO update(String username, String newUsername, Role role, String password) {
		String hash = password == null ? null : PasswordEncoder.encode(password);
		return org.coursework.mapper.user.UserMapper.toDto(userRepository.update(username, newUsername, role, hash));
	}

	public UserDTO update(String username, String newUsername, Role role, String password, Role actorRole) {
		if (actorRole == Role.ADMIN) return update(username, newUsername, role, password);
		String hash = password == null ? null : PasswordEncoder.encode(password);
		return org.coursework.mapper.user.UserMapper.toDto(userRepository.update(username, newUsername, role, hash, actorRole));
	}

	public Optional<Principal> authenticate(String username, String password) {
		Optional<User> user = userRepository.findByUsername(username);

		String hash = user.map(User::getHashedPassword).orElse(DUMMY_HASH);
		boolean ok = PasswordEncoder.check(password, hash);
		return user.filter(u -> ok).map(Principal::from);
	}

	public void recordLogin(long id) {
		userRepository.recordLogin(id);
	}

	public Principal deleteByUsername(String username, Role actorRole) {
		if (actorRole == Role.ADMIN) return deleteByUsername(username);
		return Principal.from(userRepository.deleteByUsername(username, actorRole));
	}

	public Principal deleteByUsername(String username) {
		return Principal.from(userRepository.deleteByUsername(username));
	}
}
