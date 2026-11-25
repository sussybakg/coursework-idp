package org.coursework.repository.user;

import java.util.Optional;
import org.coursework.model.entity.user.User;

public interface UserRepository {
	Optional<User> findByUsername(String username);

	User save(User user);

	User deleteByUsername(String username);

    void ensureDefaultAdmin();
}
