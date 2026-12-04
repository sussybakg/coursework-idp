package org.coursework.model.entity.user;

import static jakarta.persistence.FetchType.EAGER;
import static jakarta.persistence.GenerationType.SEQUENCE;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.coursework.security.Permission;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "roles")
public class RoleEntity {
	@Id
	@GeneratedValue(strategy = SEQUENCE)
	private long id;

	@Column(nullable = false, unique = true, length = 32)
	private String code;

	@Column(nullable = false)
	private String description;

	@ElementCollection(fetch = EAGER)
	@CollectionTable(name = "role_permissions", joinColumns = @JoinColumn(name = "role_id"))
	@Column(name = "permission", nullable = false, length = 32)
	@Enumerated(EnumType.STRING)
	private Set<Permission> permissions = new HashSet<>();

	public void replacePermissions(@NonNull Set<Permission> newPermissions) {
		permissions.clear();
		permissions.addAll(newPermissions);
	}

	public RoleEntity(@NonNull String code, @NonNull String description, @NonNull Set<Permission> permissions) {
		this.code = code;
		this.description = description;
		this.permissions = new HashSet<>(permissions);
	}
}
