package org.coursework.network.protocol;

public record OcrSettings(double dropScore, double detThresh, double boxThresh, int detMaxSide,
                          double unclipRatio, double minSize, int maxCandidates) {
}
