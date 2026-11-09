package org.coursework.document.processing.ocr;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import nu.pattern.OpenCV;
import org.coursework.exception.OcrException;
import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.coursework.document.processing.ocr.OcrHelpers.*;

public class OcrDetector {

    static { OpenCV.loadLocally(); }

    //TODO сделать в env
    private static final int DET_MAX_SIDE = 2400;
    private static final double DET_THRESH = 0.3;
    private static final double BOX_THRESH = 0.6;
    private static final double UNCLIP_RATIO = 1.5;
    private static final double MIN_SIZE = 3;
    private static final int MAX_CANDIDATES = 1000;
    private static final float[] DET_MEAN = {0.485f, 0.456f, 0.406f};
    private static final float[] DET_STD = {0.229f, 0.224f, 0.225f};

    private final OrtEnvironment env;
    private final OrtSession det;
    private final String detInput;
    private final List<String> chars;

    public OcrDetector(OrtEnvironment env, OrtSession det, String detInput, List<String> chars) {
        this.env = env;
        this.det = det;
        this.detInput = detInput;
        this.chars = chars;
    }

    public List<Point[]> detect(Mat src) {
        int h = src.rows(), w = src.cols();
        double scale = Math.min(1.0, DET_MAX_SIDE / (double) Math.max(h, w));
        int rh = Math.max(32, (int) Math.round(h * scale / 32.0) * 32);
        int rw = Math.max(32, (int) Math.round(w * scale / 32.0) * 32);

        Mat resized = new Mat();
        Imgproc.resize(src, resized, new Size(rw, rh));
        float[] input = toChw(resized, DET_MEAN, DET_STD, rw);

        float[][] prob;
        try (OnnxTensor t = OnnxTensor.createTensor(env, FloatBuffer.wrap(input), new long[]{1, 3, rh, rw});
             OrtSession.Result r = det.run(Map.of(detInput, t))) {
            prob = ((float[][][][]) r.get(0).getValue())[0][0];
        } catch (OrtException e) {
            throw new OcrException("Не удалось распознать текст", e);
        }
        int ph = prob.length, pw = prob[0].length;

        Mat probMat = new Mat(ph, pw, CvType.CV_32FC1);
        float[] flat = new float[ph * pw];
        for (int y = 0; y < ph; y++) System.arraycopy(prob[y], 0, flat, y * pw, pw);
        probMat.put(0, 0, flat);

        Mat bin = new Mat();
        Imgproc.threshold(probMat, bin, DET_THRESH, 255, Imgproc.THRESH_BINARY);
        Mat bin8 = new Mat();
        bin.convertTo(bin8, CvType.CV_8UC1);

        List<MatOfPoint> contours = new ArrayList<>();
        Imgproc.findContours(bin8, contours, new Mat(), Imgproc.RETR_LIST, Imgproc.CHAIN_APPROX_SIMPLE);

        List<Point[]> boxes = new ArrayList<>();
        int n = Math.min(contours.size(), MAX_CANDIDATES);
        for (int i = 0; i < n; i++) {
            RotatedRect rr = Imgproc.minAreaRect(new MatOfPoint2f(contours.get(i).toArray()));
            if (Math.min(rr.size.width, rr.size.height) < MIN_SIZE) continue;

            Point[] pts = orderPoints(rr);
            if (boxScore(probMat, pts) < BOX_THRESH) continue;

            // unclip: expand the rectangle by d on every side
            double d = rr.size.area() * UNCLIP_RATIO / (2 * (rr.size.width + rr.size.height));
            RotatedRect big = new RotatedRect(rr.center,
                    new Size(rr.size.width + 2 * d, rr.size.height + 2 * d), rr.angle);
            if (Math.min(big.size.width, big.size.height) < MIN_SIZE + 2) continue;

            Point[] bp = orderPoints(big);
            for (Point p : bp) { // map coordinates -> original image coordinates
                p.x = clamp(p.x * w / (double) pw, 0, w);
                p.y = clamp(p.y * h / (double) ph, 0, h);
            }
            boxes.add(bp);
        }
        return boxes;
    }

    public void sortBoxes(List<Point[]> boxes) {
        boxes.sort(Comparator.<Point[]>comparingDouble(b -> b[0].y).thenComparingDouble(b -> b[0].x));
        for (int i = 0; i < boxes.size() - 1; i++) {
            for (int j = i; j >= 0; j--) {
                Point[] a = boxes.get(j), b = boxes.get(j + 1);
                if (Math.abs(b[0].y - a[0].y) < 10 && b[0].x < a[0].x) {
                    boxes.set(j, b);
                    boxes.set(j + 1, a);
                } else break;
            }
        }
    }

    public Mat cropBox(Mat src, Point[] box) {
        int cw = (int) Math.max(dist(box[0], box[1]), dist(box[3], box[2]));
        int ch = (int) Math.max(dist(box[0], box[3]), dist(box[1], box[2]));
        if (cw < 1 || ch < 1) return null;

        MatOfPoint2f from = new MatOfPoint2f(box);
        MatOfPoint2f to = new MatOfPoint2f(new Point(0, 0), new Point(cw, 0),
                new Point(cw, ch), new Point(0, ch));
        Mat m = Imgproc.getPerspectiveTransform(from, to);
        Mat out = new Mat();
        Imgproc.warpPerspective(src, out, m, new Size(cw, ch), Imgproc.INTER_CUBIC, Core.BORDER_REPLICATE);
        if (ch >= 1.5 * cw) Core.rotate(out, out, Core.ROTATE_90_COUNTERCLOCKWISE); // vertical text
        return out;
    }

    private float boxScore(Mat prob, Point[] pts) {
        int w = prob.cols(), h = prob.rows();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -1, maxY = -1;
        for (Point p : pts) {
            minX = Math.min(minX, p.x); maxX = Math.max(maxX, p.x);
            minY = Math.min(minY, p.y); maxY = Math.max(maxY, p.y);
        }
        int x0 = (int) clamp(Math.floor(minX), 0, w - 1);
        int x1 = (int) clamp(Math.ceil(maxX), 0, w - 1);
        int y0 = (int) clamp(Math.floor(minY), 0, h - 1);
        int y1 = (int) clamp(Math.ceil(maxY), 0, h - 1);

        Mat mask = Mat.zeros(y1 - y0 + 1, x1 - x0 + 1, CvType.CV_8UC1);
        Point[] shifted = new Point[4];
        for (int i = 0; i < 4; i++) shifted[i] = new Point(pts[i].x - x0, pts[i].y - y0);
        Imgproc.fillPoly(mask, List.of(new MatOfPoint(shifted)), new Scalar(1));
        Mat roi = prob.submat(new Rect(x0, y0, x1 - x0 + 1, y1 - y0 + 1));
        return (float) Core.mean(roi, mask).val[0];
    }

    /** tl, tr, br, bl */
    private static Point[] orderPoints(RotatedRect rr) {
        Point[] p = new Point[4];
        rr.points(p);
        Point tl = p[0], br = p[0], tr = p[0], bl = p[0];
        for (Point q : p) {
            if (q.x + q.y < tl.x + tl.y) tl = q;
            if (q.x + q.y > br.x + br.y) br = q;
            if (q.y - q.x < tr.y - tr.x) tr = q;
            if (q.y - q.x > bl.y - bl.x) bl = q;
        }
        return new Point[]{new Point(tl.x, tl.y), new Point(tr.x, tr.y),
                new Point(br.x, br.y), new Point(bl.x, bl.y)};
    }

}
