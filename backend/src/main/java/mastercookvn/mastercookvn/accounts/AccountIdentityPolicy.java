package mastercookvn.mastercookvn.accounts;

import java.nio.charset.StandardCharsets;

public final class AccountIdentityPolicy {
	static final int MAXIMUM_PASSWORD_BYTES = 72;

	private static final int MINIMUM_PASSWORD_CODE_POINTS = 8;

	private AccountIdentityPolicy() {
	}


	public static String normalizePhone(String raw) {
		if (raw == null) {
			throw new InvalidPhoneException();
		}
		String phone = raw.strip().replaceAll("[\\s()\\-]", "");
		if (phone.startsWith("+84")) {
			phone = "0" + phone.substring(3);
		} else if (phone.startsWith("0084")) {
			phone = "0" + phone.substring(4);
		}
		if (!phone.matches("0[0-9]{9,10}")) {
			throw new InvalidPhoneException();
		}
		return phone;
	}


	public static String normalizeName(String raw) {
		return raw.replaceAll("(?U)\\s+", " ").strip();
	}


	public static void validateNewPassword(String raw) {
		if (raw == null || raw.codePointCount(0, raw.length()) < MINIMUM_PASSWORD_CODE_POINTS
				|| raw.getBytes(StandardCharsets.UTF_8).length > MAXIMUM_PASSWORD_BYTES) {
			throw new PasswordPolicyViolationException();
		}
	}
}
