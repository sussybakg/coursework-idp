package org.coursework.model.entity.document;

import static jakarta.persistence.EnumType.STRING;
import static jakarta.persistence.FetchType.LAZY;
import static jakarta.persistence.GenerationType.SEQUENCE;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import org.coursework.processing.analysis.fields.FieldType;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "extracted_fields", indexes = @Index(columnList = "document_id"))
public class ExtractedFieldEntity {
	@Id
	@GeneratedValue(strategy = SEQUENCE)
	private long id;

	@ManyToOne(fetch = LAZY, optional = false)
	@JoinColumn(name = "document_id")
	@OnDelete(action = OnDeleteAction.CASCADE)
	private Document document;

	@Enumerated(STRING)
	@Column(nullable = false, length = 32)
	private FieldType fieldType;

	@Column(name = "field_value", nullable = false, columnDefinition = "text")
	private String value;

	@Column(nullable = false)
	private String label;

	@Column(name = "sort_order", nullable = false)
	private int sortOrder;

	public ExtractedFieldEntity(@NonNull Document document, @NonNull FieldType fieldType, @NonNull String value, @NonNull String label, int sortOrder) {
		this.document = document;
		this.fieldType = fieldType;
		this.value = value;
		this.label = label;
		this.sortOrder = sortOrder;
	}
}
