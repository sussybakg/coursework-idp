package org.coursework.config;

import java.nio.file.Path;
import java.util.List;
import org.coursework.network.protocol.OcrSettings;

public record OcrConfig(float dropScore, int recH, int recMinW, List<Float> recMean, List<Float> recStd, int detMaxSide, double detThresh, double boxThresh,
    double unclipRatio, double minSize, int maxCandidates, List<Float> detMean, List<Float> detStd, Path detPath, Path recPath, Path dictPath) {
	public OcrConfig {
		recMean = List.copyOf(recMean);
		recStd = List.copyOf(recStd);
		detMean = List.copyOf(detMean);
		detStd = List.copyOf(detStd);
	}

	public OcrSettings settings() {
		return new OcrSettings(Double.parseDouble(Float.toString(dropScore)), detThresh, boxThresh, detMaxSide, unclipRatio, minSize, maxCandidates);
	}

	public static OcrConfig get() {
		return Holder.INSTANCE;
	}

	private static final class Holder {
		private static final OcrConfig INSTANCE = create();
	}

	private static OcrConfig create() {
		return new OcrConfig(EnvReader.read("DROP_SCORE", "0.5", Float::parseFloat), EnvReader.read("REC_H", "48", Integer::parseInt), EnvReader
		    .read("REC_MIN_W", "320", Integer::parseInt), EnvReader.read("REC_MEAN", "0.5,0.5,0.5", EnvReader::toFloatList), EnvReader.read("REC_STD",
		        "0.5,0.5,0.5", EnvReader::toFloatList), EnvReader.read("DET_MAX_SIDE", "3200", Integer::parseInt), EnvReader.read("DET_THRESH", "0.3",
		            Double::parseDouble), EnvReader.read("BOX_THRESH", "0.6", Double::parseDouble), EnvReader.read("UNCLIP_RATIO", "1.5",
		                Double::parseDouble), EnvReader.read("MIN_SIZE", "3", Double::parseDouble), EnvReader.read("MAX_CANDIDATES", "1000",
		                    Integer::parseInt), EnvReader.read("DET_MEAN", "0.485,0.456,0.406", EnvReader::toFloatList), EnvReader.read("DET_STD",
		                        "0.229,0.224,0.225", EnvReader::toFloatList), EnvReader.read("DET_PATH", "backend/ocr_models/det.onnx",
		                            EnvReader::toPath), EnvReader.read("REC_PATH", "backend/ocr_models/rec.onnx",
		                                EnvReader::toPath), EnvReader.read("DICT_PATH", "backend/ocr_models/dict.txt", EnvReader::toPath));
	}
}
