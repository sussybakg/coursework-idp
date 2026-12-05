package org.coursework.security;

import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import lombok.NonNull;
import org.coursework.model.enums.user.Role;

public class RolePermissionRegistry {
	private final Map<Role, Set<Permission>> permissions;

	public RolePermissionRegistry(@NonNull Map<Role, Set<Permission>> permissions) {
		Map<Role, Set<Permission>> copy = new EnumMap<>(Role.class);
		permissions.forEach((role, granted) -> copy.put(role, Set.copyOf(granted)));
		this.permissions = copy;
	}

	public Set<Permission> getPermissions(Role role) {
		return permissions.getOrDefault(role, Set.of());
	}

	public static Map<Role, Set<Permission>> defaults() {
		return Map.of(Role.ADMIN,
		    Set.of(Permission.USER_MANAGE, Permission.DOCUMENT_CREATE, Permission.DOCUMENT_READ, Permission.DOCUMENT_DELETE, Permission.ROLE_MANAGE,
		        Permission.BASIC_ANALYSIS, Permission.ADVANCED_ANALYSIS, Permission.CREATE_REPORT, Permission.AUDIT_READ, Permission.LOGIN_LOGOUT_DISCONNECT),
		    Role.USER,
		    Set.of(Permission.DOCUMENT_CREATE, Permission.DOCUMENT_READ, Permission.DOCUMENT_DELETE, Permission.BASIC_ANALYSIS,
		        Permission.LOGIN_LOGOUT_DISCONNECT),
		    Role.GUEST, Set.of(Permission.DOCUMENT_CREATE, Permission.DOCUMENT_READ, Permission.LOGIN_LOGOUT_DISCONNECT), Role.SUPERVISOR,
		    Set.of(Permission.DOCUMENT_CREATE, Permission.DOCUMENT_READ, Permission.DOCUMENT_DELETE, Permission.BASIC_ANALYSIS, Permission.ADVANCED_ANALYSIS,
		        Permission.ROLE_MANAGE, Permission.CREATE_REPORT, Permission.LOGIN_LOGOUT_DISCONNECT),
		    Role.ANALYST,
		    Set.of(Permission.DOCUMENT_CREATE, Permission.DOCUMENT_DELETE, Permission.DOCUMENT_READ, Permission.BASIC_ANALYSIS, Permission.ADVANCED_ANALYSIS,
		        Permission.CREATE_REPORT, Permission.LOGIN_LOGOUT_DISCONNECT),
		    Role.SECURITY_ADMIN, Set.of(Permission.USER_MANAGE, Permission.ROLE_MANAGE, Permission.AUDIT_READ, Permission.LOGIN_LOGOUT_DISCONNECT));
	}
}
