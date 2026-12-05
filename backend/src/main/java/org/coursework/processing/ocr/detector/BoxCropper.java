package org.coursework.processing.ocr.detector;

import static org.coursework.processing.ocr.util.Geometry.*;

import org.opencv.core.Core;
import org.opencv.core.Mat;
import org.opencv.core.MatOfPoint2f;
import org.opencv.core.Point;
import org.opencv.core.Size;
import org.opencv.imgproc.Imgproc;

public final class BoxCropper {
	private static final double VERTICAL_TEXT_RATIO = 1.5;

	private BoxCropper() {
	}

	public static Mat crop(Mat image, Point[] box) {
		int width = (int) Math.max(distance(box[TOP_LEFT], box[TOP_RIGHT]), distance(box[BOTTOM_LEFT], box[BOTTOM_RIGHT]));
		int height = (int) Math.max(distance(box[TOP_LEFT], box[BOTTOM_LEFT]), distance(box[TOP_RIGHT], box[BOTTOM_RIGHT]));
		if (width < 1 || height < 1) {
			return null;
		}

		MatOfPoint2f source = new MatOfPoint2f(box);
		MatOfPoint2f target = new MatOfPoint2f(new Point(0, 0), new Point(width, 0), new Point(width, height), new Point(0, height));
		Mat transform = Imgproc.getPerspectiveTransform(source, target);
		Mat crop = new Mat();
		try {
			Imgproc.warpPerspective(image, crop, transform, new Size(width, height), Imgproc.INTER_CUBIC, Core.BORDER_REPLICATE);
		} finally {
			source.release();
			target.release();
			transform.release();
		}
		if (height >= VERTICAL_TEXT_RATIO * width) {
			Core.rotate(crop, crop, Core.ROTATE_90_COUNTERCLOCKWISE);
		}
		return crop;
	}
}
