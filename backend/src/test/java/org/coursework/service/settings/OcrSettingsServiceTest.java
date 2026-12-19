package org.coursework.service.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.coursework.exception.request.BadRequestException;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.repository.settings.OcrSettingsRepository;
import org.junit.jupiter.api.Test;

class OcrSettingsServiceTest {
	private static final OcrSettings DEFAULTS = new OcrSettings(0.5, 0.3, 0.6, 3200, 1.5, 3, 1000);
	private static final OcrSettings UPDATED = new OcrSettings(0.8, 0.3, 0.6, 2400, 1.5, 3, 500);

	private final OcrSettingsRepository repository = mock(OcrSettingsRepository.class);
	private final OcrSettingsService service = new OcrSettingsService(repository, DEFAULTS);

	@Test
	void usesDefaultsUntilSettingsAreSaved() {
		when(repository.find()).thenReturn(Optional.empty(), Optional.of(UPDATED));

		assertEquals(DEFAULTS, service.current());
		assertEquals(UPDATED, service.update(UPDATED));
		verify(repository).save(UPDATED);
		assertEquals(UPDATED, service.current());
	}

	@Test
	void rejectsNonFiniteAndOutOfRangeValuesBeforeSaving() {
		var nonFinite = new OcrSettings(Double.NaN, 0.3, 0.6, 3200, 1.5, 3, 1000);
		var oversized = new OcrSettings(0.5, 0.3, 0.6, 3201, 1.5, 3, 1000);

		assertThrows(BadRequestException.class, () -> service.update(nonFinite));
		assertThrows(BadRequestException.class, () -> service.update(oversized));
		verifyNoInteractions(repository);
	}
}
