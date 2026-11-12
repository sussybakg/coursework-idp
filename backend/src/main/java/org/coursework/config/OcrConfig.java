package org.coursework.config;

import io.github.cdimascio.dotenv.Dotenv;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import org.coursework.exception.BadEnvVariableException;

public record OcrConfig(float dropScore, int recH, int recMinW, List<Float> recMean, List<Float> recStd, int detMaxSide, double detThresh, double boxThresh,
    double unclipRatio, double minSize, int maxCandidates, List<Float> detMean, List<Float> detStd, Path detPath, Path recPath, Path dictPath) {

	private static final Dotenv DOTENV = Dotenv.configure().ignoreIfMissing().load();

	public OcrConfig {
		recMean = List.copyOf(recMean);
		recStd = List.copyOf(recStd);
		detMean = List.copyOf(detMean);
		detStd = List.copyOf(detStd);
	}

	public static OcrConfig get() {
		return Holder.INSTANCE;
	}

	private static final class Holder {
		private static final OcrConfig INSTANCE = create();
	}

	private static OcrConfig create() {
        // @formatter:off
        return new OcrConfig(readVariable("DROP_SCORE", "0.5", Float::parseFloat),
                readVariable("REC_H", "48", Integer::parseInt),
                readVariable("REC_MIN_W","320", Integer::parseInt),
                readVariable("REC_MEAN", "0.5,0.5,0.5", OcrConfig::parseFloatList),
                readVariable("REC_STD", "0.5,0.5,0.5",OcrConfig::parseFloatList),
                readVariable("DET_MAX_SIDE", "2400", Integer::parseInt),
                readVariable("DET_THRESH", "0.3", Double::parseDouble),
                readVariable("BOX_THRESH", "0.6", Double::parseDouble),
                readVariable("UNCLIP_RATIO", "1.5", Double::parseDouble),
                readVariable("MIN_SIZE", "3", Double::parseDouble),
                readVariable("MAX_CANDIDATES", "1000", Integer::parseInt),
                readVariable("DET_MEAN", "0.485,0.456,0.406", OcrConfig::parseFloatList),
                readVariable("DET_STD", "0.229,0.224,0.225", OcrConfig::parseFloatList),
                readVariable("DET_PATH", "ocr_models/det.onnx", OcrConfig::toPath),
                readVariable("REC_PATH", "ocr_models/rec.onnx", OcrConfig::toPath),
                readVariable("DICT_PATH", "ocr_models/dict.txt", OcrConfig::toPath));
        // @formatter:on
    }

	private static <T> T readVariable(String name, String defaultValue, Function<String, T> converter) {
		String raw = DOTENV.get(name, defaultValue);
		if (raw == null || raw.isBlank()) {
			throw new BadEnvVariableException("Не задана переменная окружения " + name);
		}
		try {
			return converter.apply(raw);
		} catch (RuntimeException e) {
			throw new BadEnvVariableException("Не удалось прочитать переменную окружения " + name + ": " + raw, e);
		}
	}

	private static List<Float> parseFloatList(String raw) {
		String s = raw.trim();
		if (s.startsWith("[") && s.endsWith("]")) {
			s = s.substring(1, s.length() - 1);
		}
		return Arrays.stream(s.split(",")).map(String::trim).filter(v -> !v.isEmpty()).map(Float::parseFloat).toList();
	}

	private static Path toPath(String value) {
		try {
			return Path.of(value).toAbsolutePath().normalize();
		} catch (InvalidPathException e) {
			throw new IllegalArgumentException("Некорректный путь: " + value, e);
		}
	}
}
