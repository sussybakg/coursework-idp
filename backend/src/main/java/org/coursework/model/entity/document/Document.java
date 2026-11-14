package org.coursework.model.entity.document;

import static jakarta.persistence.EnumType.STRING;
import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.SEQUENCE;

import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NonNull;
import org.coursework.model.entity.user.User;
import org.coursework.model.enums.document.DocumentFormat;
import org.coursework.model.enums.document.DocumentStatus;
import org.coursework.model.enums.document.DocumentType;
import org.coursework.model.enums.document.TextSource;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Getter
@Entity
@Table(name = "documents", indexes = @Index(columnList = "sha256"))
public class Document {
	@Id
	@GeneratedValue(strategy = SEQUENCE)
	private long id;

	@ManyToOne(fetch = LAZY, optional = false)
	@JoinColumn(name = "owner_id")
	@OnDelete(action = OnDeleteAction.CASCADE)
	private User owner;

	@Column(nullable = false)
	private String originalFilename;

	@Enumerated(STRING)
	@Column(nullable = false)
	private DocumentFormat format;

	@Column(nullable = false)
	private long sizeBytes;

	@Column(nullable = false, length = 64)
	private String sha256;

	@Column(nullable = false, unique = true)
	private String storageKey;

	@Enumerated(STRING)
	@Column(nullable = false)
	private DocumentStatus status;

	@Column(nullable = false)
	private Instant uploadedAt;

	@Column(columnDefinition = "text")
	private String documentText;

    @Enumerated(STRING)
    private TextSource textSource;

	@Enumerated(STRING)
	private DocumentType docType;

	@Column(columnDefinition = "text")
	private String summary;

	public Document() {
	}

	public Document(@NonNull User owner, @NonNull String originalFilename, @NonNull DocumentFormat format, long sizeBytes, @NonNull String sha256,
	    @NonNull String storageKey, @NonNull DocumentStatus status, @NonNull Instant uploadedAt, String documentText, @NonNull DocumentType docType,
	    String summary) {
		this.docType = docType;
		this.format = format;
		this.originalFilename = originalFilename;
		this.owner = owner;
		this.sha256 = sha256;
		this.sizeBytes = sizeBytes;
		this.status = status;
		this.storageKey = storageKey;
		this.summary = summary;
		this.uploadedAt = uploadedAt;
		this.documentText = documentText;
	}
}
