package org.coursework.network.action.settings;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.coursework.exception.request.BadRequestException;
import org.coursework.mapper.JsonSupport;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.service.settings.OcrSettingsService;
import org.junit.jupiter.api.Test;

class OcrSettingsActionTest {
	private final JsonSupport json = new JsonSupport();
	private final OcrSettingsService service = mock(OcrSettingsService.class);
	private final OcrSettingsAction action = new OcrSettingsAction(service, json);

	@Test
	void forwardsTypedSettings() {
		var settings = new OcrSettings(0.7, 0.3, 0.6, 1600, 1.5, 3, 500);
		when(service.update(settings)).thenReturn(settings);

		var result = action.execute(new Request(1, Operation.UPDATE_OCR_SETTINGS, json.write(settings)), null);

		assertEquals(settings, json.read(result.response().data(), OcrSettings.class));
	}

	@Test
	void refusesFractionalSizeBeforeCallingService() {
		String body = """
		    {"dropScore":0.7,"detThresh":0.3,"boxThresh":0.6,"detMaxSide":1600.5,
		     "unclipRatio":1.5,"minSize":3,"maxCandidates":500}
		    """;

		assertThrows(BadRequestException.class, () -> action.execute(new Request(1, Operation.UPDATE_OCR_SETTINGS, body), null));
		verifyNoInteractions(service);
	}
}
