package org.coursework.model.entity.settings;

import org.coursework.network.protocol.OcrSettings;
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

	@Column(name = "drop_score", nullable = false)
	private double dropScore;

	@Column(name = "det_thresh", nullable = false)
	private double detThresh;

	@Column(name = "box_thresh", nullable = false)
	private double boxThresh;

	@Column(name = "det_max_side", nullable = false)
	private int detMaxSide;

	@Column(name = "unclip_ratio", nullable = false)
	private double unclipRatio;

	@Column(name = "min_size", nullable = false)
	private double minSize;

	@Column(name = "max_candidates", nullable = false)
	private int maxCandidates;

	public OcrSettings toSettings() {
		return new OcrSettings(dropScore, detThresh, boxThresh, detMaxSide, unclipRatio, minSize, maxCandidates);
	}
}
