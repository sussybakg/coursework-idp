package org.coursework.repository.user;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.coursework.exception.ServerException;
import org.coursework.exception.request.NullParametersException;
import org.coursework.exception.system.RepositoryException;
import org.coursework.exception.user.LastAdminException;
import org.coursework.exception.user.UserAlreadyExistsException;
import org.coursework.exception.user.UserNotFoundException;
import org.coursework.model.entity.lock.SystemLock;
import org.coursework.model.entity.user.RoleEntity;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.user.Role;
import org.coursework.util.PasswordEncoder;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.exception.ConstraintViolationException;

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
	public User create(String username, String hashedPassword, Role role) {
		if (username == null || hashedPassword == null || role == null) {
			throw new NullParametersException("Отсутствуют необходимые поля");
		}

		try {
			return sessionFactory.fromTransaction(session -> {
				User user = new User(username, hashedPassword, findRole(session, role));
				session.persist(user);
				session.flush();
				return user;
			});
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

	private static RoleEntity findRole(Session session, Role role) {
		return session.createSelectionQuery("from RoleEntity r where r.code = :code", RoleEntity.class).setParameter("code", role.name())
			.uniqueResultOptional().orElseThrow(() -> new RepositoryException("Роль не найдена в справочнике: " + role));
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
					Long adminCount = session.createSelectionQuery("SELECT COUNT(u) FROM User u WHERE u.roleEntity.code = :role", Long.class)
						.setParameter("role", Role.ADMIN.name()).getSingleResult();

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
	public List<User> findAll() {
		try {
			return sessionFactory.fromTransaction(session -> session.createSelectionQuery("from User u order by u.username", User.class).getResultList());
		} catch (Exception e) {
			throw new RepositoryException("Ошибка получения списка пользователей", e);
		}
	}

	@Override
	public User update(String username, String newUsername, Role role, String hashedPassword) {
		if (username == null || username.isBlank()) {
			throw new NullParametersException("Username не может быть null или пустым");
		}
		try {
			return sessionFactory.fromTransaction(session -> {
				session.createSelectionQuery("from SystemLock l where l.id = :id", SystemLock.class).setParameter("id", 1L)
					.setLockMode(LockModeType.PESSIMISTIC_WRITE).getSingleResult();
				User user = session.createSelectionQuery("from User where username = :username", User.class).setParameter("username", username)
					.uniqueResultOptional().orElseThrow(() -> new UserNotFoundException("Не найден пользователь с username = " + username));
				if (role != null && role != user.getRole()) {
					if (user.getRole() == Role.ADMIN) {
						Long adminCount = session.createSelectionQuery("SELECT COUNT(u) FROM User u WHERE u.roleEntity.code = :role", Long.class)
							.setParameter("role", Role.ADMIN.name()).getSingleResult();
						if (adminCount <= 1) {
							throw new LastAdminException("Нельзя снять роль администратора с последнего администратора системы");
						}
					}
					user.changeRole(findRole(session, role));
				}
				if (hashedPassword != null) {
					user.changePassword(hashedPassword);
				}
				if (newUsername != null && !newUsername.equals(user.getUsername())) {
					user.rename(newUsername);
				}
				session.flush();
				return user;
			});
		} catch (ConstraintViolationException e) {
			switch (e.getKind()) {
				case UNIQUE -> throw new UserAlreadyExistsException("Пользователь с таким именем уже существует", e);
				default -> throw new RepositoryException("Ошибка изменения пользователя", e);
			}
		} catch (ServerException e) {
			throw e;
		} catch (Exception e) {
			throw new RepositoryException("Ошибка изменения пользователя", e);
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
				session.persist(new User(defaultUsername, PasswordEncoder.encode(defaultPassword), findRole(session, Role.ADMIN)));
			}
		});
	}
}
