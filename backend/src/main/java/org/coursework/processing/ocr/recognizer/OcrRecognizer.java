package org.coursework.processing.ocr.recognizer;

import java.util.List;
import org.coursework.config.OcrConfig;
import org.coursework.processing.ocr.Line;
import org.coursework.processing.ocr.util.ImageConverter;
import org.coursework.processing.ocr.util.Normalization;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;
import org.coursework.processing.ocr.util.OnnxModel;

public class OcrRecognizer {
	private final OnnxModel model;
	private final CtcDecoder decoder;
	private final Normalization normalization;
	private final int inputHeight;
	private final int minInputWidth;

	public OcrRecognizer(OnnxModel model, List<String> alphabet, OcrConfig config) {
		this.model = model;
		this.decoder = new CtcDecoder(alphabet);
		this.normalization = Normalization.of(config.recMean(), config.recStd());
		this.inputHeight = config.recH();
		this.minInputWidth = config.recMinW();
	}

	public Line recognize(Mat crop, Point[] box) {
		int scaledWidth = Math.max(1, (int) Math.ceil(inputHeight * (double) crop.cols() / crop.rows()));
		int inputWidth = Math.max(minInputWidth, scaledWidth);

		float[] input = prepareInput(crop, scaledWidth, inputWidth);
		float[][] steps = ((float[][][]) model.run(input, 1, 3, inputHeight, inputWidth))[0];
		CtcDecoder.Result decoded = decoder.decode(steps);
		return new Line(box, decoded.text(), decoded.score());
	}

	private float[] prepareInput(Mat crop, int scaledWidth, int paddedWidth) {
		Mat resized = new Mat();
		try {
			Imgproc.resize(crop, resized, new Size(scaledWidth, inputHeight));
			return ImageConverter.toChw(resized, normalization, paddedWidth);
		} finally {
			resized.release();
		}
	}
}
