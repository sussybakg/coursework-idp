package org.coursework.model.entity.document;

import static jakarta.persistence.GenerationType.SEQUENCE;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "document_types")
public class DocumentTypeEntity {
	@Id
	@GeneratedValue(strategy = SEQUENCE)
	private long id;

	@Column(nullable = false, unique = true, length = 32)
	private String code;

	@Column(nullable = false)
	private String title;

	public DocumentTypeEntity(@NonNull String code, @NonNull String title) {
		this.code = code;
		this.title = title;
	}
}
