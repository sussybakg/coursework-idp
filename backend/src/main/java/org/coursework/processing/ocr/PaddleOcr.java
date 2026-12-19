package org.coursework.processing.ocr;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import org.coursework.config.OcrConfig;
import org.coursework.exception.document.OcrException;
import org.coursework.network.protocol.OcrSettings;
import org.coursework.processing.ocr.detector.BoxCropper;
import org.coursework.processing.ocr.detector.OcrDetector;
import org.coursework.processing.ocr.recognizer.OcrRecognizer;
import org.coursework.processing.ocr.util.Normalization;
import org.coursework.processing.ocr.util.OnnxModel;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.imgcodecs.Imgcodecs;

public class PaddleOcr implements AutoCloseable {
	private static final String BLANK_SYMBOL = "";
	private static final String SPACE_SYMBOL = " ";

	private final OnnxModel detectionModel;
	private final OnnxModel recognitionModel;
	private final Normalization detectorNormalization;
	private final OcrRecognizer recognizer;
	private final Function<Mat, List<Line>> defaultRecognizer;

	public PaddleOcr(OcrConfig config) throws OrtException, IOException {
		List<String> alphabet = loadAlphabet(config.dictPath());
		OrtEnvironment environment = OrtEnvironment.getEnvironment();
		try (OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
			OnnxModel detection = OnnxModel.open("детектор", environment, config.detPath(), options);
			try {
				this.recognitionModel = OnnxModel.open("распознаватель", environment, config.recPath(), options);
			} catch (OrtException | RuntimeException e) {
				detection.closeQuietly();
				throw e;
			}
			this.detectionModel = detection;
		}
		this.detectorNormalization = Normalization.of(config.detMean(), config.detStd());
		this.recognizer = new OcrRecognizer(recognitionModel, alphabet, config);
		this.defaultRecognizer = forSettings(config.settings());
	}

	private static List<String> loadAlphabet(Path dictionaryPath) throws IOException {
		List<String> alphabet = new ArrayList<>();
		alphabet.add(BLANK_SYMBOL);
		alphabet.addAll(Files.readAllLines(dictionaryPath));
		alphabet.add(SPACE_SYMBOL);
		return alphabet;
	}

	public List<Line> recognize(Path imagePath) {
		Mat image = Imgcodecs.imread(imagePath.toString(), Imgcodecs.IMREAD_COLOR);
		try {
			if (image.empty()) {
				throw new OcrException("Не удалось прочитать изображение: " + imagePath);
			}
			return recognize(image);
		} finally {
			image.release();
		}
	}

	public List<Line> recognize(Mat image) {
		return defaultRecognizer.apply(image);
	}

	public Function<Mat, List<Line>> forSettings(OcrSettings settings) {
		OcrDetector detector = new OcrDetector(detectionModel, detectorNormalization, settings);
		float minScore = (float) settings.dropScore();
		return image -> recognize(image, detector, minScore);
	}

	private List<Line> recognize(Mat image, OcrDetector detector, float minScore) {
		List<Line> lines = new ArrayList<>();
		for (Point[] box : detector.detect(image)) {
			Line line = recognizeBox(image, box);
			if (line != null && !line.text().isBlank() && line.score() >= minScore) {
				lines.add(line);
			}
		}
		return lines;
	}

	private Line recognizeBox(Mat image, Point[] box) {
		Mat crop = BoxCropper.crop(image, box);
		if (crop == null) {
			return null;
		}
		try {
			return recognizer.recognize(crop, box);
		} finally {
			crop.release();
		}
	}

	@Override
	public void close() {
		OcrException failure = null;
		for (OnnxModel model : List.of(detectionModel, recognitionModel)) {
			try {
				model.close();
			} catch (OrtException e) {
				if (failure == null) {
					failure = new OcrException("Не удалось закрыть модели OCR", e);
				}
			}
		}
		if (failure != null) {
			throw failure;
		}
	}
}
