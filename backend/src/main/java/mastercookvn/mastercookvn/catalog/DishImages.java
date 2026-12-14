package mastercookvn.mastercookvn.catalog;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.UUID;

public final class DishImages {
	private DishImages() {
	}


	public static String normalizeExternalUrl(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized = value.strip();
		if (normalized.codePoints().anyMatch(codePoint -> Character.isWhitespace(codePoint)
				|| Character.isSpaceChar(codePoint) || Character.isISOControl(codePoint))) {
			throw new InvalidDishImageException();
		}
		URI uri;
		try {
			uri = new URI(normalized);
		} catch (URISyntaxException exception) {
			throw new InvalidDishImageException();
		}
		if (!isValidSource(uri)) {
			throw new InvalidDishImageException();
		}
		return normalized;
	}


	private static boolean isValidSource(URI uri) {
		boolean http = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
		int port = uri.getPort();
		return uri.isAbsolute() && http && uri.getHost() != null && uri.getRawUserInfo() == null && port != 0
				&& port <= 65535 && !uri.getRawAuthority().endsWith(":");
	}


	public static void validateSources(UUID imageId, String externalImageUrl) {
		String normalized = normalizeExternalUrl(externalImageUrl);
		if (imageId != null && normalized != null) {
			throw new InvalidDishImageException();
		}
	}
}
