package org.coursework.repository.reference;

import java.util.Map;
import java.util.Set;
import org.coursework.model.enums.user.Role;
import org.coursework.security.Permission;

public interface ReferenceDataRepository {
	void seed();

	Map<Role, Set<Permission>> loadPermissions();
}
