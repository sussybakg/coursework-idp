package org.coursework.processing.ocr;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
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
	private final float DROP_SCORE;

	private final OrtEnvironment env = OrtEnvironment.getEnvironment();
	private final OrtSession det;
	private final OrtSession rec;
	private final OcrDetector detector;
	private final OcrRecognizer recognizer;

	public PaddleOcr(OcrConfig ocrConfig) throws Exception {
		OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
		det = env.createSession(ocrConfig.detPath().toString(), opts);
		rec = env.createSession(ocrConfig.recPath().toString(), opts);
		DROP_SCORE = ocrConfig.dropScore();
		String detInput = det.getInputNames().iterator().next();
		String recInput = rec.getInputNames().iterator().next();

		List<String> chars = new ArrayList<>();
		chars.add("");
		chars.addAll(Files.readAllLines(ocrConfig.dictPath()));
		chars.add(" ");
		this.recognizer = new OcrRecognizer(env, rec, recInput, chars, ocrConfig);
		this.detector = new OcrDetector(env, det, detInput, ocrConfig);
	}

	public List<Line> recognize(Path imagePath) {
		Mat src = Imgcodecs.imread(imagePath.toString(), Imgcodecs.IMREAD_COLOR);
		if (src.empty())
			throw new OcrException("Не удалось прочитать изображение: " + imagePath);
		return recognize(src);
	}

	public List<Line> recognize(Mat src) {
		List<Point[]> boxes = detector.detect(src);
		detector.sortBoxes(boxes);

		List<Line> result = new ArrayList<>();
		for (Point[] box : boxes) {
			Mat crop = detector.cropBox(src, box);
			if (crop == null)
				continue;
			Line l = recognizer.recognizeLine(crop, box);
			if (l != null && !l.text().isBlank() && l.score() >= DROP_SCORE)
				result.add(l);
		}
		return result;
	}

	@Override
	public void close() {
		try {
			det.close();
			rec.close();
		} catch (OrtException e) {
			throw new OcrException("Не удалось закрыть Ort-сессии", e);
		}
	}
}
