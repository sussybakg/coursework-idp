package org.coursework.network.action.settings;

import org.coursework.exception.request.BadRequestException;
import org.coursework.mapper.JsonSupport;
import org.coursework.network.action.Action;
import org.coursework.network.dispatch.DispatchResult;
import org.coursework.network.dispatch.RequestContext;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.network.protocol.Operation;
import org.coursework.network.protocol.Request;
import org.coursework.security.Permission;
import org.coursework.service.settings.OcrSettingsService;
import tools.jackson.databind.JsonNode;

public class OcrSettingsAction implements Action {
	private final OcrSettingsService service;
	private final JsonSupport json;

	public OcrSettingsAction(OcrSettingsService service, JsonSupport json) {
		this.service = service;
		this.json = json;
	}

	@Override
	public DispatchResult execute(Request request, RequestContext context) {
		if (request.operation() == Operation.UPDATE_OCR_SETTINGS) {
			var settings = service.update(readSettings(json.readObject(request)));
			return DispatchResult.success(request, "Параметры OCR сохранены", json.write(settings));
		}
		return DispatchResult.success(request, "Параметры OCR", json.write(service.current()));
	}

	private static OcrSettings readSettings(JsonNode body) {
		return new OcrSettings(decimal(body, "dropScore", "DROP_SCORE"), decimal(body, "detThresh", "DET_THRESH"), decimal(body, "boxThresh",
		    "BOX_THRESH"), integer(body, "detMaxSide", "DET_MAX_SIDE"), decimal(body, "unclipRatio",
		        "UNCLIP_RATIO"), decimal(body, "minSize", "MIN_SIZE"), integer(body, "maxCandidates", "MAX_CANDIDATES"));
	}

	private static double decimal(JsonNode body, String key, String name) {
		JsonNode node = body.path(key);
		if (!node.isNumber())
			throw new BadRequestException(name + " должен быть числом");
		return node.asDouble();
	}

	private static int integer(JsonNode body, String key, String name) {
		JsonNode node = body.path(key);
		if (!node.isIntegralNumber() || !node.canConvertToInt())
			throw new BadRequestException(name + " должен быть целым числом");
		return node.asInt();
	}

	@Override
	public Permission getPermission() {
		return Permission.OCR_SETTINGS_MANAGE;
	}
}
