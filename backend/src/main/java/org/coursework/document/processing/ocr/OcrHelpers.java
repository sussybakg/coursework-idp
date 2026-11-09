package org.coursework.document.processing.ocr;

import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.Point;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;

public class OcrHelpers {
    // ===================================================================
    // Helpers
    // ===================================================================

    /** BGR uint8 Mat -> CHW float, (x/255 - mean)/std, width padded with zeros up to padW. */
    public static float[] toChw(Mat bgr, float[] mean, float[] std, int padW) {
        int h = bgr.rows(), w = bgr.cols();
        byte[] buf = new byte[h * w * 3];
        bgr.get(0, 0, buf);
        float[] out = new float[3 * h * padW];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int base = (y * w + x) * 3;
                for (int c = 0; c < 3; c++) {
                    float v = (buf[base + c] & 0xFF) / 255f;
                    out[c * h * padW + y * padW + x] = (v - mean[c]) / std[c];
                }
            }
        }
        return out;
    }

    public static double dist(Point a, Point b) { return Math.hypot(a.x - b.x, a.y - b.y); }

    public static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

    /** BufferedImage -> OpenCV Mat in BGR order. */
    public static Mat toMat(BufferedImage src) {
        BufferedImage bgr = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_3BYTE_BGR);
        Graphics2D g = bgr.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        byte[] data = ((DataBufferByte) bgr.getRaster().getDataBuffer()).getData();
        Mat m = new Mat(bgr.getHeight(), bgr.getWidth(), CvType.CV_8UC3);
        m.put(0, 0, data);
        return m;
    }
}
