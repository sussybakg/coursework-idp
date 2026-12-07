package org.coursework.model.entity.settings;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "ocr_settings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OcrSettingsEntity {
	@Id
	private int id;

	@Column(nullable = false, columnDefinition = "text")
	private String settings;
}
