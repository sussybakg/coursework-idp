package org.coursework.model.entity.audit;

import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.SEQUENCE;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.coursework.model.entity.user.User;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "audit_log", indexes = @Index(columnList = "user_id"))
public class AuditLog {
	@Id
	@GeneratedValue(strategy = SEQUENCE)
	private long id;

	@ManyToOne(fetch = LAZY)
	@JoinColumn(name = "user_id")
	@OnDelete(action = OnDeleteAction.SET_NULL)
	private User user;

	@Column(nullable = false)
	private String username;

	@Column(nullable = false, length = 64)
	private String operation;

	private String target;

	@Column(nullable = false)
	private boolean success;

	@Column(length = 1000)
	private String message;

	@Column(nullable = false)
	private Instant createdAt;

	public AuditLog(User user, @NonNull String username, @NonNull String operation, String target, boolean success, String message,
	    @NonNull Instant createdAt) {
		this.user = user;
		this.username = username;
		this.operation = operation;
		this.target = target;
		this.success = success;
		this.message = message;
		this.createdAt = createdAt;
	}
}
