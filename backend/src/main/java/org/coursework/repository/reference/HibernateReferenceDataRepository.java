package org.coursework.repository.reference;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import org.coursework.exception.system.RepositoryException;
import org.coursework.model.entity.document.DocumentTypeEntity;
import org.coursework.model.entity.user.RoleEntity;
import org.coursework.model.enums.document.DocumentType;
import org.coursework.model.enums.user.Role;
import org.coursework.security.Permission;
import org.coursework.security.RolePermissionRegistry;
import org.hibernate.SessionFactory;

public class HibernateReferenceDataRepository implements ReferenceDataRepository {
	private static final Map<Role, String> ROLE_DESCRIPTIONS = new EnumMap<>(Map.of(Role.ADMIN, "Администратор системы", Role.USER, "Сотрудник компании",
	    Role.GUEST, "Гость", Role.SUPERVISOR, "Руководитель", Role.ANALYST, "Аналитик", Role.SECURITY_ADMIN, "Администратор безопасности"));

	private final SessionFactory sessionFactory;

	public HibernateReferenceDataRepository(SessionFactory sessionFactory) {
		this.sessionFactory = sessionFactory;
	}

	@Override
	public void seed() {
		try {
			Map<Role, Set<Permission>> defaults = RolePermissionRegistry.defaults();
			sessionFactory.inTransaction(session -> {
				for (Role role : Role.values()) {
					Set<Permission> permissions = defaults.getOrDefault(role, Set.of());
					RoleEntity existing = session.createSelectionQuery("from RoleEntity r where r.code = :code", RoleEntity.class)
					    .setParameter("code", role.name()).uniqueResult();
					if (existing == null) {
						session.persist(new RoleEntity(role.name(), ROLE_DESCRIPTIONS.getOrDefault(role, role.name()), permissions));
					} else if (!existing.getPermissions().equals(permissions)) {
						existing.replacePermissions(permissions);
					}
				}
				for (DocumentType type : DocumentType.values()) {
					boolean exists = session.createSelectionQuery("select count(t) from DocumentTypeEntity t where t.code = :code", Long.class)
					    .setParameter("code", type.name()).getSingleResult() > 0;
					if (!exists) {
						session.persist(new DocumentTypeEntity(type.name(), type.title()));
					}
				}
			});
		} catch (Exception e) {
			throw new RepositoryException("Ошибка начального заполнения справочников", e);
		}
	}

	@Override
	public Map<Role, Set<Permission>> loadPermissions() {
		try {
			return sessionFactory.fromTransaction(session -> {
				Map<Role, Set<Permission>> result = new EnumMap<>(Role.class);
				for (RoleEntity entity : session.createSelectionQuery("from RoleEntity", RoleEntity.class).list()) {
					try {
						result.put(Role.valueOf(entity.getCode()), Set.copyOf(entity.getPermissions()));
					} catch (IllegalArgumentException ignored) {
						continue;
					}
				}
				return result;
			});
		} catch (Exception e) {
			throw new RepositoryException("Ошибка загрузки прав ролей", e);
		}
	}
}
