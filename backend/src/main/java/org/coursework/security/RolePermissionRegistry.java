package org.coursework.security;

import java.util.Map;
import java.util.Set;
import org.coursework.model.enums.user.Role;

public class RolePermissionRegistry {
	private final Map<Role, Set<Permission>> permissions;

	public RolePermissionRegistry() {
		permissions = Map.of(Role.ADMIN, Set.of(Permission.USER_MANAGE, Permission.DOCUMENT_CREATE, Permission.DOCUMENT_READ, Permission.DOCUMENT_DELETE,
		    Permission.ROLE_MANAGE, Permission.BASIC_ANALYSIS, Permission.ADVANCED_ANALYSIS, Permission.CREATE_REPORT, Permission.LOGIN_LOGOUT_DISCONNECT),
		    Role.USER,
		    Set.of(Permission.DOCUMENT_CREATE, Permission.DOCUMENT_READ, Permission.DOCUMENT_DELETE, Permission.BASIC_ANALYSIS,
		        Permission.LOGIN_LOGOUT_DISCONNECT),
		    Role.GUEST, Set.of(Permission.LOGIN_LOGOUT_DISCONNECT), Role.SUPERVISOR,
		    Set.of(Permission.DOCUMENT_CREATE, Permission.DOCUMENT_READ, Permission.DOCUMENT_DELETE, Permission.BASIC_ANALYSIS, Permission.ADVANCED_ANALYSIS,
		        Permission.ROLE_MANAGE, Permission.CREATE_REPORT, Permission.LOGIN_LOGOUT_DISCONNECT),
		    Role.ANALYST,
		    Set.of(Permission.DOCUMENT_CREATE, Permission.DOCUMENT_DELETE, Permission.DOCUMENT_READ, Permission.BASIC_ANALYSIS, Permission.ADVANCED_ANALYSIS,
		        Permission.CREATE_REPORT, Permission.LOGIN_LOGOUT_DISCONNECT),
		    Role.SECURITY_ADMIN, Set.of(Permission.USER_MANAGE, Permission.ROLE_MANAGE, Permission.LOGIN_LOGOUT_DISCONNECT));
	}

	public Set<Permission> getPermissions(Role role) {
		return permissions.getOrDefault(role, Set.of());
	}
}
