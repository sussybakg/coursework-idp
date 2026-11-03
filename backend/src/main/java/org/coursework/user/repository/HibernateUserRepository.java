package org.coursework.user.repository;

import org.coursework.exception.NullParametersException;
import org.coursework.exception.RepositoryException;
import org.coursework.exception.UserAlreadyExistsException;
import org.coursework.user.entity.User;
import org.coursework.user.enums.Role;
import org.hibernate.SessionFactory;
import org.hibernate.exception.ConstraintViolationException;
import org.mindrot.jbcrypt.BCrypt;

import java.util.Optional;

public class HibernateUserRepository implements UserRepository{
    private final SessionFactory sessionFactory;
    private final String defaultUsername;
    private final String defaultPassword;

    public HibernateUserRepository(SessionFactory sessionFactory, String defaultUsername, String defaultPassword) {
        this.sessionFactory = sessionFactory;
        this.defaultUsername = defaultUsername;
        this.defaultPassword = defaultPassword;
    }

    public Optional<User> findByUsername(String username) {
        if (username == null) {
            return Optional.empty();
        }
        return sessionFactory.fromTransaction(session ->
                session.createSelectionQuery("from User where username = :username", User.class)
                        .setParameter("username", username)
                        .uniqueResultOptional());
    }

    public User save(User user) {
        if (user == null) {
            throw new NullParametersException("Сохраняемый пользователь null");
        }

        try {
            sessionFactory.inTransaction(session -> {
                session.persist(user);
                session.flush();
            });
            return user;
        } catch(ConstraintViolationException e) {
            switch(e.getKind()) {
                case NOT_NULL -> throw new NullParametersException("Отсутствуют необходимые поля", e);
                case UNIQUE -> throw new UserAlreadyExistsException("Пользователь с таким именем уже существует", e);
                default -> throw new RepositoryException("Ошибка сохранения пользователя", e);
            }
        } catch (Exception e) {
            throw new RepositoryException("Ошибка сохранения пользователя", e);
        }
    }

    public void deleteByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new NullParametersException("Username не может быть null или пустым");
        }
        try {
            sessionFactory.inTransaction(session -> {
                session.createSelectionQuery("from User where username = :username", User.class)
                        .setParameter("username", username)
                        .uniqueResultOptional()
                        .ifPresent(session::remove);
            });
        } catch (Exception e) {
            throw new RepositoryException("Ошибка удаления пользователя с username = " + username, e);
        }
    }

    public void init() {
        sessionFactory.inTransaction(session -> {
            Long userCount = session.createSelectionQuery(
                    "SELECT COUNT(u) FROM User u",
                    Long.class
            ).getSingleResult();

            if (userCount == 0) {
                User admin = new User(
                        defaultUsername,
                        BCrypt.hashpw(defaultPassword, BCrypt.gensalt()),
                        Role.ADMIN
                );

                session.persist(admin);
            }
        });
    }
}
