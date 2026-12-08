package mastercookvn.mastercookvn.attachments;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;

/**
 * Builds public object URLs from the storage configuration and an attachment's
 * key. URLs are never stored: the database keeps only the key, so changing the
 * bucket or CDN address changes every generated URL.
 */
@Component
public class AttachmentUrls {
	private final String publicBaseUrl;

	public AttachmentUrls(@Value("${app.storage.public-base-url:}") String publicBaseUrl) {
		this.publicBaseUrl = normalize(publicBaseUrl);
	}


	/**
	 * Returns the public URL, or {@code null} when there is no attachment, no
	 * stored key yet, or no storage address configured for this environment.
	 */
	public String urlFor(Attachment attachment) {
		if (attachment == null || publicBaseUrl == null) {
			return null;
		}
		String key = attachment.getStorageKey();
		if (key == null || key.isBlank()) {
			return null;
		}
		return publicBaseUrl + "/" + UriUtils.encodePath(stripLeadingSlashes(key), StandardCharsets.UTF_8);
	}


	private static String normalize(String configured) {
		if (configured == null || configured.isBlank()) {
			return null;
		}
		String base = configured.strip();
		if (!isPublicHttpBase(URI.create(base))) {
			throw new IllegalArgumentException(
					"app.storage.public-base-url must be an absolute http(s) URL without query or fragment");
		}
		return base.replaceAll("/+$", "");
	}


	private static boolean isPublicHttpBase(URI uri) {
		String scheme = uri.getScheme();
		boolean http = "https".equalsIgnoreCase(scheme) || "http".equalsIgnoreCase(scheme);
		return http && uri.getHost() != null && uri.getQuery() == null && uri.getFragment() == null;
	}


	private static String stripLeadingSlashes(String key) {
		return key.replaceFirst("^/+", "");
	}
}
