package org.coursework.processing.ocr;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.coursework.config.OcrConfig;
import org.coursework.exception.OcrException;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.imgcodecs.Imgcodecs;

public class PaddleOcr implements AutoCloseable {
	private final float dropScore;
	private final OrtEnvironment env = OrtEnvironment.getEnvironment();
	private final OrtSession det;
	private final OrtSession rec;
	private final OcrDetector detector;
	private final OcrRecognizer recognizer;

	public PaddleOcr(OcrConfig ocrConfig) throws OrtException, IOException {
		OrtSession detSession = null;
		OrtSession recSession = null;
		try (OrtSession.SessionOptions opts = new OrtSession.SessionOptions()) {
			detSession = env.createSession(ocrConfig.detPath().toString(), opts);
			recSession = env.createSession(ocrConfig.recPath().toString(), opts);

			String detInput = detSession.getInputNames().iterator().next();
			String recInput = recSession.getInputNames().iterator().next();

			List<String> chars = new ArrayList<>();
			chars.add("");
			chars.addAll(Files.readAllLines(ocrConfig.dictPath()));
			chars.add(" ");

			this.recognizer = new OcrRecognizer(env, recSession, recInput, chars, ocrConfig);
			this.detector = new OcrDetector(env, detSession, detInput, ocrConfig);
			this.dropScore = ocrConfig.dropScore();
			this.det = detSession;
			this.rec = recSession;
		} catch (OrtException | IOException | RuntimeException e) {
			closeQuietly(detSession);
			closeQuietly(recSession);
			throw e;
		}
	}

	public List<Line> recognize(Path imagePath) {
		Mat src = Imgcodecs.imread(imagePath.toString(), Imgcodecs.IMREAD_COLOR);
		try {
			if (src.empty())
				throw new OcrException("Не удалось прочитать изображение: " + imagePath);
			return recognize(src);
		} finally {
			src.release();
		}
	}

	public List<Line> recognize(Mat src) {
		List<Point[]> boxes = detector.detect(src);
		detector.sortBoxes(boxes);
		List<Line> result = new ArrayList<>();
		for (Point[] box : boxes) {
			Mat crop = detector.cropBox(src, box);
			if (crop == null)
				continue;
			try {
				Line line = recognizer.recognizeLine(crop, box);
				if (line != null && !line.text().isBlank() && line.score() >= dropScore)
					result.add(line);
			} finally {
				crop.release();
			}
		}
		return result;
	}

	@Override
	public void close() {
		OcrException failure = null;
		for (OrtSession session : new OrtSession[]{det, rec}) {
			try {
				session.close();
			} catch (OrtException e) {
				if (failure == null)
					failure = new OcrException("Не удалось закрыть Ort-сессии", e);
			}
		}
		if (failure != null)
			throw failure;
	}

	private static void closeQuietly(OrtSession session) {
		if (session == null)
			return;
		try {
			session.close();
		} catch (OrtException ignored) {
		}
	}
}
