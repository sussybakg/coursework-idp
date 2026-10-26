package org.coursework.user;

import org.coursework.util.PasswordEncoder;

import java.util.Optional;

public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User save(String username, String password) {
        return userRepository.save(
                new User(username,
                        PasswordEncoder.encode(password),
                        Role.USER)
        );
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public boolean check(String username, String password) {
        Optional<User> user = userRepository.findByUsername(username);
        return user.isPresent() && PasswordEncoder.check(password, user.get().getPassword());
    }
}
