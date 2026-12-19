package org.coursework.repository.user;

import java.util.List;
import java.util.Optional;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.user.Role;

public interface UserRepository {
	Optional<User> findByUsername(String username);

	User create(String username, String hashedPassword, Role role);

	User deleteByUsername(String username);

	User deleteByUsername(String username, Role actorRole);

	List<User> findAll();

	User update(String username, String newUsername, Role role, String hashedPassword);

	User update(String username, String newUsername, Role role, String hashedPassword, Role actorRole);

	void recordLogin(long id);

	void ensureDefaultAdmin();
}
