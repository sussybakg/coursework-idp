package org.coursework.repository.user;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.coursework.exception.*;
import org.coursework.model.entity.lock.SystemLock;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.user.Role;
import org.hibernate.SessionFactory;
import org.hibernate.exception.ConstraintViolationException;
import org.coursework.util.PasswordEncoder;

public class HibernateUserRepository implements UserRepository {
	private final SessionFactory sessionFactory;
	private final String defaultUsername;
	private final String defaultPassword;

	public HibernateUserRepository(SessionFactory sessionFactory, String defaultUsername, String defaultPassword) {
		this.sessionFactory = sessionFactory;
		this.defaultUsername = defaultUsername;
		this.defaultPassword = defaultPassword;
	}

	@Override
	public Optional<User> findByUsername(String username) {
		if (username == null) {
			return Optional.empty();
		}
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery("from User where username = :username", User.class)
			    .setParameter("username", username).uniqueResultOptional());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка поиска пользователя", e);
		}
	}

	@Override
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
		} catch (ConstraintViolationException e) {
			switch (e.getKind()) {
				case NOT_NULL -> throw new NullParametersException("Отсутствуют необходимые поля", e);
				case UNIQUE -> throw new UserAlreadyExistsException("Пользователь с таким именем уже существует", e);
				default -> throw new RepositoryException("Ошибка сохранения пользователя", e);
			}
		} catch (ServerException e) {
			throw e;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка сохранения пользователя", e);
		}
	}

	@Override
	public User deleteByUsername(String username) {
		if (username == null || username.isBlank()) {
			throw new NullParametersException("Username не может быть null или пустым");
		}
		try {
			return sessionFactory.fromTransaction(session -> {
				session.createSelectionQuery("from SystemLock l where l.id = :id", SystemLock.class).setParameter("id", 1L)
				    .setLockMode(LockModeType.PESSIMISTIC_WRITE).getSingleResult();

				User user = session.createSelectionQuery("from User where username = :username", User.class).setParameter("username", username)
				    .uniqueResultOptional().orElseThrow(() -> new UserNotFoundException("Не найден пользователь с username = " + username));

				if (user.getRole() == Role.ADMIN) {
					Long adminCount = session.createSelectionQuery("SELECT COUNT(u) FROM User u WHERE u.role = :role", Long.class)
					    .setParameter("role", Role.ADMIN).getSingleResult();

					if (adminCount <= 1) {
						throw new LastAdminException("Нельзя удалить последнего администратора системы");
					}
				}

				session.remove(user);
				return user;
			});
		} catch (ServerException e) {
			throw e;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка удаления пользователя", e);
		}
	}

    @Override
	public void ensureDefaultAdmin() {
		sessionFactory.inTransaction(session -> {
			SystemLock systemLock = session.find(SystemLock.class, 1L);

			if (systemLock == null) {
				session.persist(new SystemLock(1L));
			}

			Long userCount = session.createSelectionQuery("SELECT COUNT(u) FROM User u", Long.class).getSingleResult();

			if (userCount == 0) {
				User admin = new User(defaultUsername, PasswordEncoder.encode(defaultPassword), Role.ADMIN);

				session.persist(admin);
			}


		});
	}
}
