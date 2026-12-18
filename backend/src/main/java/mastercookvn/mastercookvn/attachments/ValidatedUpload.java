package mastercookvn.mastercookvn.attachments;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import static mastercookvn.mastercookvn.attachments.AttachmentDtos.*;

record ValidatedUpload(Upload upload, String digest) {
	private static final int MAX_BYTES = 10 * 1024 * 1024;

	static ValidatedUpload read(AttachmentPurpose purpose, Upload input) {
		if (input == null || input.content() == null) {
			throw new IllegalArgumentException("Thiếu nội dung tệp tải lên.");
		}
		byte[] bytes = readBytes(input);
		String type = requireMediaType(purpose, input, bytes);
		String name = normalizedName(input.originalName());
		try {
			String digest = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
			return new ValidatedUpload(new Upload(name, type, bytes.length, () -> new ByteArrayInputStream(bytes)),
					digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 unavailable", exception);
		}
	}


	private static byte[] readBytes(Upload input) {
		if (input.size() <= 0 || input.size() > MAX_BYTES) {
			throw new IllegalArgumentException("Tệp phải có dung lượng từ 1 byte đến 10 MiB.");
		}
		byte[] bytes;
		try (var stream = input.content().getInputStream()) {
			bytes = stream.readNBytes(MAX_BYTES + 1);
		} catch (IOException exception) {
			throw new IllegalStateException("Không đọc được tệp tải lên.", exception);
		}
		if (bytes.length != input.size() || bytes.length > MAX_BYTES) {
			throw new IllegalArgumentException("Dung lượng tệp không hợp lệ.");
		}
		return bytes;
	}


	private static String requireMediaType(AttachmentPurpose purpose, Upload input, byte[] bytes) {
		String type = mediaType(bytes);
		if (!type.equals(input.contentType()) || (purpose != AttachmentPurpose.DISH_IMAGE && type.equals("image/webp"))
				|| (purpose == AttachmentPurpose.DISH_IMAGE && type.equals("application/pdf"))) {
			throw new IllegalArgumentException("Định dạng tệp không phù hợp với mục đích tải lên.");
		}
		return type;
	}


	private static String normalizedName(String name) {
		if (name == null || name.isBlank() || name.length() > 255 || name.chars().anyMatch(Character::isISOControl)) {
			throw new IllegalArgumentException("Tên tệp không hợp lệ.");
		}
		String normalized = name.replace('\\', '/');
		normalized = normalized.substring(normalized.lastIndexOf('/') + 1).strip();
		if (normalized.isEmpty()) {
			throw new IllegalArgumentException("Tên tệp không hợp lệ.");
		}
		return normalized;
	}


	private static String mediaType(byte[] bytes) {
		String header = new String(bytes, 0, Math.min(bytes.length, 12), StandardCharsets.ISO_8859_1);
		if (header.startsWith("\u0089PNG\r\n\u001a\n")) {
			return "image/png";
		}
		if (header.startsWith("\u00ff\u00d8\u00ff")) {
			return "image/jpeg";
		}
		if (header.startsWith("RIFF") && header.endsWith("WEBP") && bytes.length >= 12) {
			return "image/webp";
		}
		if (header.startsWith("%PDF-")) {
			return "application/pdf";
		}
		throw new IllegalArgumentException("Chỉ chấp nhận tệp JPEG, PNG, WebP hoặc PDF có chữ ký hợp lệ.");
	}
}
