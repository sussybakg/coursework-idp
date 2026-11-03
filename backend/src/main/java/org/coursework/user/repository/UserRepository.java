package org.coursework.user.repository;

import org.coursework.user.entity.User;

import java.util.Optional;

public interface UserRepository {
    Optional<User> findByUsername(String username);
    User save(User user);
    void deleteByUsername(String username);
    void init();
}
