package org.coursework.user;

import jakarta.persistence.PersistenceException;
import org.coursework.config.HibernateConfiguration;
import org.hibernate.SessionFactory;

import java.util.Optional;

public class UserRepository {
    private static UserRepository INSTANCE = null;
    private final SessionFactory sessionFactory;

    private UserRepository() {
        sessionFactory = HibernateConfiguration.getSessionFactory();
    }
    public static UserRepository getInstance() {
        if(INSTANCE == null) {
            INSTANCE = new UserRepository();
        }
        return INSTANCE;
    }

    public Optional<User> findByUsername(String username) {
        return sessionFactory.fromTransaction(session ->
                session.createSelectionQuery("from User where username = :username", User.class)
                        .setParameter("username", username)
                        .uniqueResultOptional());
    }

    public User save(User user) {
        sessionFactory.inTransaction(session -> session.persist(user));
        return user;
    }
}
