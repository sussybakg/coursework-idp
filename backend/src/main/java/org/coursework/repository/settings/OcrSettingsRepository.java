package org.coursework.repository.settings;

import java.util.Optional;
import org.coursework.network.protocol.OcrSettings;

public interface OcrSettingsRepository {
	Optional<OcrSettings> find();

	void save(OcrSettings settings);
}
