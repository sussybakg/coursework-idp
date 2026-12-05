package org.coursework.processing.ocr.recognizer;

import java.util.List;
import org.coursework.exception.document.OcrException;

public final class CtcDecoder {
	private static final int BLANK = 0;

	public record Result(String text, float score) {
	}

	private final List<String> alphabet;

	public CtcDecoder(List<String> alphabet) {
		this.alphabet = List.copyOf(alphabet);
	}

	public Result decode(float[][] steps) {
		int classes = steps[0].length;
		if (classes != alphabet.size()) {
			throw new OcrException("Словарь не совпадает с моделью: модель выдаёт " + classes + " классов, в словаре " + alphabet.size());
		}

		StringBuilder text = new StringBuilder();
		float scoreSum = 0;
		int symbols = 0;
		int previous = BLANK;
		for (float[] step : steps) {
			int best = argMax(step);
			if (best != BLANK && best != previous) {
				text.append(alphabet.get(best));
				scoreSum += step[best];
				symbols++;
			}
			previous = best;
		}
		return new Result(text.toString(), symbols == 0 ? 0f : scoreSum / symbols);
	}

	private static int argMax(float[] values) {
		int best = 0;
		for (int i = 1; i < values.length; i++) {
			if (values[i] > values[best]) {
				best = i;
			}
		}
		return best;
	}
}
