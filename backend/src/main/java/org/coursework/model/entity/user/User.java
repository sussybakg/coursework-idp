package org.coursework.model.entity.user;

import static jakarta.persistence.FetchType.EAGER;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;
import org.coursework.model.enums.user.Role;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "users")
public class User {
	@Id
	@GeneratedValue(strategy = GenerationType.SEQUENCE)
	@Column(nullable = false)
	private long id;

	@Column(unique = true, nullable = false)
	private String username;

	@Column(nullable = false)
	private String hashedPassword;

	@ManyToOne(fetch = EAGER, optional = false)
	@JoinColumn(name = "role_id")
	private RoleEntity roleEntity;

	@Column(name = "last_login")
	private Instant lastLogin;

	public User(long id, String username, String hashedPassword, RoleEntity roleEntity) {
		this(username, hashedPassword, roleEntity);
		this.id = id;
	}

	@Builder
	public User(@NonNull String username, @NonNull String hashedPassword, @NonNull RoleEntity roleEntity) {
		this.username = username;
		this.hashedPassword = hashedPassword;
		this.roleEntity = roleEntity;
	}

	public void changeRole(@NonNull RoleEntity roleEntity) {
		this.roleEntity = roleEntity;
	}

	public void rename(@NonNull String username) {
		this.username = username;
	}

	public void changePassword(@NonNull String hashedPassword) {
		this.hashedPassword = hashedPassword;
	}

	public Role getRole() {
		return Role.valueOf(roleEntity.getCode());
	}
}
