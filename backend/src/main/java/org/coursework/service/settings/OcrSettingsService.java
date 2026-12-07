package org.coursework.service.settings;

import org.coursework.exception.request.BadRequestException;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.repository.settings.OcrSettingsRepository;

public class OcrSettingsService {
	private final OcrSettingsRepository repository;
	private final OcrSettings defaults;

	public OcrSettingsService(OcrSettingsRepository repository, OcrSettings defaults) {
		this.repository = repository;
		this.defaults = defaults;
	}

	public OcrSettings current() {
		return repository.find().orElse(defaults);
	}

	public OcrSettings update(OcrSettings settings) {
		checkRange("DROP_SCORE", settings.dropScore(), 0, 1);
		checkRange("DET_THRESH", settings.detThresh(), 0, 1);
		checkRange("BOX_THRESH", settings.boxThresh(), 0, 1);
		checkRange("DET_MAX_SIDE", settings.detMaxSide(), 32, Math.max(3200, defaults.detMaxSide()));
		checkRange("UNCLIP_RATIO", settings.unclipRatio(), 0.1, Math.max(5, defaults.unclipRatio()));
		checkRange("MIN_SIZE", settings.minSize(), 1, Math.max(100, defaults.minSize()));
		checkRange("MAX_CANDIDATES", settings.maxCandidates(), 1, Math.max(1000, defaults.maxCandidates()));

		repository.save(settings);
		return settings;
	}

	private static void checkRange(String name, double value, double min, double max) {
		if (!Double.isFinite(value) || value < min || value > max)
			throw new BadRequestException(name + " должен быть числом от " + min + " до " + max);
	}

	private static void checkRange(String name, int value, int min, int max) {
		if (value < min || value > max)
			throw new BadRequestException(name + " должен быть целым числом от " + min + " до " + max);
	}
}
