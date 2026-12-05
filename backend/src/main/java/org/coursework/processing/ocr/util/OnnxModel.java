package org.coursework.processing.ocr.util;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.nio.FloatBuffer;
import java.nio.file.Path;
import java.util.Map;
import lombok.extern.log4j.Log4j2;
import org.coursework.exception.document.OcrException;

@Log4j2
public final class OnnxModel implements AutoCloseable {
	private final String name;
	private final OrtEnvironment environment;
	private final OrtSession session;
	private final String inputName;

	private OnnxModel(String name, OrtEnvironment environment, OrtSession session) {
		this.name = name;
		this.environment = environment;
		this.session = session;
		this.inputName = session.getInputNames().iterator().next();
	}

	public static OnnxModel open(String name, OrtEnvironment environment, Path modelPath, OrtSession.SessionOptions options) throws OrtException {
		return new OnnxModel(name, environment, environment.createSession(modelPath.toString(), options));
	}

	public Object run(float[] input, long... shape) {
		try (OnnxTensor tensor = OnnxTensor.createTensor(environment, FloatBuffer.wrap(input), shape);
		    OrtSession.Result result = session.run(Map.of(inputName, tensor))) {
			return result.get(0).getValue();
		} catch (OrtException e) {
			throw new OcrException("Ошибка работы модели OCR (" + name + ")", e);
		}
	}

	@Override
	public void close() throws OrtException {
		session.close();
	}

	public void closeQuietly() {
		try {
			session.close();
		} catch (OrtException e) {
			log.warn("Не удалось закрыть модель OCR ({})", name, e);
		}
	}
}
