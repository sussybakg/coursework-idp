package org.coursework.user;

import lombok.extern.java.Log;
import org.coursework.exception.NullParametersException;
import org.coursework.exception.RepositoryException;
import org.coursework.exception.UserAlreadyExistsException;
import org.hibernate.PersistentObjectException;
import org.hibernate.SessionFactory;
import org.hibernate.exception.ConstraintViolationException;

import java.util.Optional;

@Log
public class UserRepository {
    private final SessionFactory sessionFactory;

    public UserRepository(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;

        // initAdmin("admin", "admin");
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

        try{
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
        } catch (PersistentObjectException e) {
            throw new RepositoryException("Ошибка сохранения пользователя", e);
        }
    }

    public void deleteByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("Username не может быть null или пустым");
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

    private void initAdmin(String username, String password) {
        User admin = new User(username, password, Role.ADMIN);
        save(admin);
    }
}
