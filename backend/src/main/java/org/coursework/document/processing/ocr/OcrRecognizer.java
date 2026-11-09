package org.coursework.document.processing.ocr;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import org.coursework.exception.OcrException;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

import java.nio.FloatBuffer;
import java.util.List;
import java.util.Map;

import static org.coursework.document.processing.ocr.OcrHelpers.*;

public class OcrRecognizer {
    // ---- recognition parameters ----
    private static final int REC_H = 48;
    private static final int REC_MIN_W = 320;
    private static final float[] REC_MEAN = {0.5f, 0.5f, 0.5f};
    private static final float[] REC_STD = {0.5f, 0.5f, 0.5f};

    private final OrtEnvironment env;
    private final OrtSession rec;
    private final String recInput;
    private final List<String> chars;

    public OcrRecognizer(OrtEnvironment env, OrtSession rec, String recInput, List<String> chars) {
        this.env = env;
        this.rec = rec;
        this.recInput = recInput;
        this.chars = chars;
    }

    public Line recognizeLine(Mat crop, Point[] box) {
        int h = crop.rows(), w = crop.cols();
        int rw = Math.max(1, (int) Math.ceil(REC_H * (double) w / h));
        int imgW = Math.max(REC_MIN_W, rw);

        Mat resized = new Mat();
        Imgproc.resize(crop, resized, new Size(rw, REC_H));
        float[] input = toChw(resized, REC_MEAN, REC_STD, imgW); // right side padded with zeros

        float[][] seq;
        try (OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(input), new long[]{1, 3, REC_H, imgW});
             OrtSession.Result r = rec.run(Map.of(recInput, t))) {
            seq = ((float[][][]) r.get(0).getValue())[0];
        } catch (OrtException e) {
            throw new OcrException("Не удалось распознать строку", e);
        }

        int classes = seq[0].length;
        if (classes != chars.size()) {
            throw new OcrException("dict.txt mismatch: model outputs " + classes
                    + " classes, dictionary gives " + chars.size());
        }

        // greedy CTC decode
        StringBuilder sb = new StringBuilder();
        float sum = 0;
        int cnt = 0, prev = 0;
        for (float[] step : seq) {
            int best = 0;
            float max = step[0];
            for (int c = 1; c < classes; c++) if (step[c] > max) { max = step[c]; best = c; }
            if (best != 0 && best != prev) {
                sb.append(chars.get(best));
                sum += max;
                cnt++;
            }
            prev = best;
        }
        return new Line(box, sb.toString(), cnt == 0 ? 0f : sum / cnt);
    }
}
