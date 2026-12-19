package org.coursework.model.enums.document;

import java.util.Optional;

public enum DocumentFormat {
	PDF("pdf"), DOCX("docx"), TXT("txt"), JPG("jpg", "jpeg"), PNG("png");

	private final String[] extensions;

	DocumentFormat(String... filenames) {
		this.extensions = filenames;
	}

	public boolean isImage() {
		return this == JPG || this == PNG;
	}

	public static Optional<DocumentFormat> fromFilename(String filename) {
		if (filename == null)
			return Optional.empty();
		int dot = filename.lastIndexOf('.');
		if (dot < 0 || dot == filename.length() - 1)
			return Optional.empty();
		String extension = filename.substring(dot + 1);
		for (DocumentFormat format : values()) {
			for (String ext : format.extensions) {
				if (ext.equalsIgnoreCase(extension))
					return Optional.of(format);
			}
		}
		return Optional.empty();
	}
}
