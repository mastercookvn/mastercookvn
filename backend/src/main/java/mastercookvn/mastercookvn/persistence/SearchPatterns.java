package mastercookvn.mastercookvn.persistence;

import java.util.Locale;

public final class SearchPatterns {
	private SearchPatterns() {
	}


	public static String contains(String text) {
		if (text == null || text.isBlank()) {
			return null;
		}
		String escaped = text.strip().toLowerCase(Locale.ROOT)
				.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
		return "%" + escaped + "%";
	}
}
