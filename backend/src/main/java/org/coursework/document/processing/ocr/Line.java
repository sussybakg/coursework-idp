package org.coursework.document.processing.ocr;

import org.opencv.core.Point;

public record Line(Point[] box, String text, float score) {}

