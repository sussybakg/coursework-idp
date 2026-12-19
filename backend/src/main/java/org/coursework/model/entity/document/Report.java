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

	@Column(name = "source_filename", nullable = false)
	private String sourceFilename;

	public static String titleFor(String filename) {
		return "Отчёт по документу: " + filename;
	}

	@Transient
	public String getTitle() {
		return titleFor(sourceFilename);
	}

	@Column(nullable = false, unique = true)
	private String storageKey;

	@Column(nullable = false)
	private long sizeBytes;

	@Column(nullable = false)
	private Instant createdAt;

	public Report() {
	}

	public Report(@NonNull User owner, @NonNull String sourceFilename, @NonNull String storageKey, long sizeBytes, @NonNull Instant createdAt) {
		this.owner = owner;
		this.sourceFilename = sourceFilename;
		this.storageKey = storageKey;
		this.sizeBytes = sizeBytes;
		this.createdAt = createdAt;
	}
}
