package org.coursework.repository.settings;

import java.util.Optional;
import org.coursework.exception.system.RepositoryException;
import org.coursework.model.entity.settings.OcrSettingsEntity;
import org.coursework.network.protocol.OcrSettings;
import org.hibernate.SessionFactory;

public final class HibernateOcrSettingsRepository implements OcrSettingsRepository {
	private static final int SETTINGS_ID = 1;

	private final SessionFactory sessions;

	public HibernateOcrSettingsRepository(SessionFactory sessions) {
		this.sessions = sessions;
	}

	@Override
	public Optional<OcrSettings> find() {
		try {
			return sessions
			    .fromTransaction(session -> Optional.ofNullable(session.find(OcrSettingsEntity.class, SETTINGS_ID)).map(OcrSettingsEntity::toSettings));
		} catch (RuntimeException e) {
			throw new RepositoryException("Не удалось прочитать параметры OCR", e);
		}
	}

	@Override
	public void save(OcrSettings settings) {
		try {
			sessions.inTransaction(session -> session.createNativeMutationQuery("""
			    insert into ocr_settings (id, drop_score, det_thresh, box_thresh, det_max_side, unclip_ratio, min_size, max_candidates)
			    values (:id, :dropScore, :detThresh, :boxThresh, :detMaxSide, :unclipRatio, :minSize, :maxCandidates)
			    on conflict (id) do update set
			        drop_score = excluded.drop_score,
			        det_thresh = excluded.det_thresh,
			        box_thresh = excluded.box_thresh,
			        det_max_side = excluded.det_max_side,
			        unclip_ratio = excluded.unclip_ratio,
			        min_size = excluded.min_size,
			        max_candidates = excluded.max_candidates
			    """).setParameter("id", SETTINGS_ID).setParameter("dropScore", settings.dropScore()).setParameter("detThresh", settings.detThresh())
			    .setParameter("boxThresh", settings.boxThresh()).setParameter("detMaxSide", settings.detMaxSide())
			    .setParameter("unclipRatio", settings.unclipRatio()).setParameter("minSize", settings.minSize())
			    .setParameter("maxCandidates", settings.maxCandidates()).executeUpdate());
		} catch (RuntimeException e) {
			throw new RepositoryException("Не удалось сохранить параметры OCR", e);
		}
	}
}
