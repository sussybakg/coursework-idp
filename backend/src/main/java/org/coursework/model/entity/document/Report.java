package org.coursework.model.entity.document;

import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.SEQUENCE;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NonNull;
import org.coursework.model.entity.user.User;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Getter
@Entity
@Table(name = "reports", indexes = @Index(columnList = "owner_id"))
public class Report {
	@Id
	@GeneratedValue(strategy = SEQUENCE)
	private long id;

	@ManyToOne(fetch = LAZY, optional = false)
	@JoinColumn(name = "owner_id")
	@OnDelete(action = OnDeleteAction.CASCADE)
	private User owner;

	@Column(nullable = false)
	private String title;

	@Column(nullable = false)
	private String sourceStorageKey;

	@Column(nullable = false, unique = true)
	private String storageKey;

	@Column(nullable = false)
	private long sizeBytes;

	@Column(nullable = false)
	private Instant createdAt;

	public Report() {
	}

	public Report(@NonNull User owner, @NonNull String title, @NonNull String sourceStorageKey, @NonNull String storageKey, long sizeBytes,
	    @NonNull Instant createdAt) {
		this.owner = owner;
		this.title = title;
		this.sourceStorageKey = sourceStorageKey;
		this.storageKey = storageKey;
		this.sizeBytes = sizeBytes;
		this.createdAt = createdAt;
	}
}
