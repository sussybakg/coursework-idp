package org.coursework.repository.user;

import java.util.List;
import java.util.Optional;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.user.Role;

public interface UserRepository {
	Optional<User> findByUsername(String username);

	User create(String username, String hashedPassword, Role role);

	User deleteByUsername(String username);

	List<User> findAll();

	User update(String username, String newUsername, Role role, String hashedPassword);

	void recordLogin(long id);

	void ensureDefaultAdmin();
}
