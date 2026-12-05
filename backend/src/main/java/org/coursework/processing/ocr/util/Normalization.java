package org.coursework.processing.ocr.util;

import java.util.List;

public record Normalization(float[] mean, float[] std) {
	public static Normalization of(List<Float> mean, List<Float> std) {
		return new Normalization(toArray(mean), toArray(std));
	}

	private static float[] toArray(List<Float> values) {
		float[] array = new float[values.size()];
		for (int i = 0; i < array.length; i++) {
			array[i] = values.get(i);
		}
		return array;
	}
}
