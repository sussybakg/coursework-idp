package org.coursework.model.entity.document;

import static jakarta.persistence.EnumType.STRING;
import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.SEQUENCE;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.coursework.model.enums.document.TextSource;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "document_texts")
public class DocumentText {
	@Id
	@GeneratedValue(strategy = SEQUENCE)
	private long id;

	@OneToOne(fetch = LAZY, optional = false)
	@JoinColumn(name = "document_id", unique = true)
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Document document;

	@Column(name = "content", nullable = false, columnDefinition = "text")
	private String content;

	@Enumerated(STRING)
	@Column(nullable = false)
	private TextSource source;

	@Column(nullable = false)
	private boolean fieldsExtracted;

	public DocumentText(@NonNull Document document, @NonNull String content, @NonNull TextSource source) {
		this.document = document;
		this.content = content;
		this.source = source;
	}

	public void replace(@NonNull String content, @NonNull TextSource source) {
		this.content = content;
		this.source = source;
		this.fieldsExtracted = false;
	}

	public void markFieldsExtracted() {
		this.fieldsExtracted = true;
	}
}
