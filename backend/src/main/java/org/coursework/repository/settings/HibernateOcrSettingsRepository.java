package org.coursework.repository.settings;

import java.util.Optional;
import org.coursework.exception.system.RepositoryException;
import org.coursework.mapper.JsonSupport;
import org.coursework.model.entity.settings.OcrSettingsEntity;
import org.coursework.network.protocol.OcrSettings;
import org.hibernate.SessionFactory;

public final class HibernateOcrSettingsRepository implements OcrSettingsRepository {
	private static final int SETTINGS_ID = 1;

	private final SessionFactory sessions;
	private final JsonSupport json;

	public HibernateOcrSettingsRepository(SessionFactory sessions, JsonSupport json) {
		this.sessions = sessions;
		this.json = json;
	}

	@Override
	public Optional<OcrSettings> find() {
		try {
			return sessions.fromTransaction(session -> Optional.ofNullable(session.find(OcrSettingsEntity.class, SETTINGS_ID))
			    .map(saved -> json.read(saved.getSettings(), OcrSettings.class)));
		} catch (RuntimeException e) {
			throw new RepositoryException("Не удалось прочитать параметры OCR", e);
		}
	}

	@Override
	public void save(OcrSettings settings) {
		try {
			String serialized = json.write(settings);
			sessions.inTransaction(session -> session.createNativeMutationQuery("""
			    insert into ocr_settings (id, settings) values (:id, :settings)
			    on conflict (id) do update set settings = excluded.settings
			    """).setParameter("id", SETTINGS_ID).setParameter("settings", serialized).executeUpdate());
		} catch (RuntimeException e) {
			throw new RepositoryException("Не удалось сохранить параметры OCR", e);
		}
	}
}
