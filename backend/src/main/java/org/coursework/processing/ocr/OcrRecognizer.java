package org.coursework.processing.ocr;

import static org.coursework.processing.ocr.OcrHelpers.*;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.nio.FloatBuffer;
import java.util.List;
import java.util.Map;
import org.coursework.config.OcrConfig;
import org.coursework.exception.OcrException;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

public class OcrRecognizer {
	private final int recH;
	private final int recMinW;
	private final float[] recMean;
	private final float[] recStd;

	private final OrtEnvironment env;
	private final OrtSession rec;
	private final String recInput;
	private final List<String> chars;

	public OcrRecognizer(OrtEnvironment env, OrtSession rec, String recInput, List<String> chars, OcrConfig ocrConfig) {
		this.env = env;
		this.rec = rec;
		this.recInput = recInput;
		this.chars = chars;

		recH = ocrConfig.recH();
		recMinW = ocrConfig.recMinW();
		recMean = toFloatArray(ocrConfig.recMean());
		recStd = toFloatArray(ocrConfig.recStd());
	}

	public Line recognizeLine(Mat crop, Point[] box) {
		int h = crop.rows(), w = crop.cols();
		int rw = Math.max(1, (int) Math.ceil(recH * (double) w / h));
		int imgW = Math.max(recMinW, rw);

		float[] input;
		Mat resized = new Mat();
		try {
			Imgproc.resize(crop, resized, new Size(rw, recH));
			input = toChw(resized, recMean, recStd, imgW); // right side padded with zeros
		} finally {
			resized.release();
		}

		float[][] seq;
		try (OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(input), new long[]{1, 3, recH, imgW});
		    OrtSession.Result r = rec.run(Map.of(recInput, t))) {
			seq = ((float[][][]) r.get(0).getValue())[0];
		} catch (OrtException e) {
			throw new OcrException("Не удалось распознать строку", e);
		}

		int classes = seq[0].length;
		if (classes != chars.size()) {
			throw new OcrException("dict.txt mismatch: model outputs " + classes + " classes, dictionary gives " + chars.size());
		}

        StringBuilder sb = new StringBuilder();
		float sum = 0;
		int cnt = 0, prev = 0;
		for (float[] step : seq) {
			int best = 0;
			float max = step[0];
			for (int c = 1; c < classes; c++)
				if (step[c] > max) {
					max = step[c];
					best = c;
				}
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
