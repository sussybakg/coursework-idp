package org.coursework.document.processing.ocr;

import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import org.coursework.exception.OcrException;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.imgcodecs.Imgcodecs;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PaddleOcr implements AutoCloseable {
    private static final float DROP_SCORE = 0.5f;

    private final OrtEnvironment env = OrtEnvironment.getEnvironment();
    private final OrtSession det;
    private final OrtSession rec;
    private final String detInput;
    private final String recInput;
    private final OcrDetector detector;
    private final OcrRecognizer recognizer;
    private final List<String> chars = new ArrayList<>(); // index 0 = CTC blank

    public PaddleOcr(Path detModel, Path recModel, Path dictFile) throws Exception {
        OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
        det = env.createSession(detModel.toString(), opts);
        rec = env.createSession(recModel.toString(), opts);
        detInput = det.getInputNames().iterator().next();
        recInput = rec.getInputNames().iterator().next();

        chars.add("");                                    // blank
        for (String line : Files.readAllLines(dictFile)) chars.add(line);
        chars.add(" ");                                   // use_space_char

        this.recognizer = new OcrRecognizer(env, rec, recInput, chars);
        this.detector = new OcrDetector(env, det, detInput, chars);
    }

    public List<Line> recognize(Path imagePath) {
        Mat src = Imgcodecs.imread(imagePath.toString(), Imgcodecs.IMREAD_COLOR);
        if (src.empty()) throw new OcrException("Не удалось прочитать изображение: " + imagePath);
        return recognize(src);
    }

    public List<Line> recognize(Mat src) {
        List<Point[]> boxes = detector.detect(src);
        detector.sortBoxes(boxes);

        List<Line> result = new ArrayList<>();
        for (Point[] box : boxes) {
            Mat crop = detector.cropBox(src, box);
            if (crop == null) continue;
            Line l = recognizer.recognizeLine(crop, box);
            if (l != null && !l.text().isBlank() && l.score() >= DROP_SCORE) result.add(l);
        }
        return result;
    }

    @Override
    public void close(){
        try {
            det.close();
            rec.close();
        } catch (OrtException e) {
            throw new OcrException("Не удалось закрыть Ort-сессии", e);
        }
    }
}
