package org.coursework.user.service;

import org.coursework.user.dto.Principal;
import org.coursework.user.entity.User;
import org.coursework.user.enums.Role;
import org.coursework.user.repository.UserRepository;
import org.coursework.util.PasswordEncoder;

import java.util.Optional;

public class UserService {
    private final UserRepository userRepository;
    private static final String DUMMY_HASH = PasswordEncoder.encode("dummy-password");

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

    public Optional<Principal> authenticate(String username, String password) {
        Optional<User> user = userRepository.findByUsername(username);

        String hash = user.map(User::getHashedPassword).orElse(DUMMY_HASH);
        boolean ok = PasswordEncoder.check(password, hash);
        return user.filter(u -> ok).map(Principal::from);
    }

    public void deleteByUsername(String username){
        userRepository.deleteByUsername(username);
    }
}
