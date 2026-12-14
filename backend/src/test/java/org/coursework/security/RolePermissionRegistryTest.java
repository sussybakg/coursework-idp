package org.coursework.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;

import org.coursework.model.enums.user.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Соответствие ролей и прав")
class RolePermissionRegistryTest {
	@Test
	void renamedPermissionsPreserveAccess() {
		var defaults = RolePermissionRegistry.defaults();
		for (Role role : Role.values()) {
			assertTrue(defaults.get(role).contains(Permission.OCR_SETTINGS_MANAGE) == Set.of(Role.ADMIN, Role.SUPERVISOR, Role.SECURITY_ADMIN).contains(role));
			assertTrue(defaults.get(role).contains(Permission.REPORT_MANAGE) == Set.of(Role.ADMIN, Role.SUPERVISOR, Role.ANALYST).contains(role));
			assertTrue(
			    defaults.get(role).contains(Permission.DOCUMENT_ANALYSIS) == Set.of(Role.ADMIN, Role.SUPERVISOR, Role.ANALYST, Role.USER).contains(role));
		}
	}

	@Test
	@DisplayName("defaults() содержит все роли")
	void defaultsCoverAllRoles() {
		Map<Role, Set<Permission>> defaults = RolePermissionRegistry.defaults();
		for (Role role : Role.values()) {
			assertTrue(defaults.containsKey(role), "нет роли " + role);
		}
	}

	@Test
	@DisplayName("ADMIN имеет все права")
	void adminHasAll() {
		RolePermissionRegistry registry = new RolePermissionRegistry(RolePermissionRegistry.defaults());
		for (Permission p : Permission.values()) {
			assertTrue(registry.getPermissions(Role.ADMIN).contains(p), "ADMIN без " + p);
		}
	}

	@Test
	@DisplayName("GUEST не имеет USER_MANAGE и DOCUMENT_DELETE")
	void guestRestricted() {
		RolePermissionRegistry registry = new RolePermissionRegistry(RolePermissionRegistry.defaults());
		Set<Permission> guest = registry.getPermissions(Role.GUEST);
		assertFalse(guest.contains(Permission.USER_MANAGE));
		assertFalse(guest.contains(Permission.DOCUMENT_DELETE));
	}

	@Test
	@DisplayName("USER имеет DOCUMENT_READ, но не USER_MANAGE")
	void userPermissions() {
		RolePermissionRegistry registry = new RolePermissionRegistry(RolePermissionRegistry.defaults());
		Set<Permission> user = registry.getPermissions(Role.USER);
		assertTrue(user.contains(Permission.DOCUMENT_READ));
		assertFalse(user.contains(Permission.USER_MANAGE));
	}

	@Test
	@DisplayName("Неизвестная роль — пустой набор")
	void unknownRoleEmpty() {
		RolePermissionRegistry empty = new RolePermissionRegistry(Map.of());
		assertTrue(empty.getPermissions(Role.GUEST).isEmpty());
		assertTrue(empty.getPermissions(Role.ADMIN).isEmpty());
	}

	@Test
	@DisplayName("null в конструктор — исключение")
	void nullConstructor() {
		assertThrows(NullPointerException.class, () -> new RolePermissionRegistry(null));
	}

	@Test
	@DisplayName("Копия защищает от изменения исходной map")
	void defensiveCopy() {
		Map<Role, Set<Permission>> source = new EnumMap<>(Role.class);
		source.put(Role.USER, Set.of(Permission.DOCUMENT_READ));
		RolePermissionRegistry registry = new RolePermissionRegistry(source);
		source.put(Role.USER, Set.of(Permission.USER_MANAGE));
		assertFalse(registry.getPermissions(Role.USER).contains(Permission.USER_MANAGE));
	}
}
