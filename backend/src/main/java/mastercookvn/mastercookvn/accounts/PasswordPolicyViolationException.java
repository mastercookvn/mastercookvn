package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;

public final class PasswordPolicyViolationException extends ApplicationException {
	public PasswordPolicyViolationException() {
		super(Kind.INVALID_INPUT, "PASSWORD_POLICY_VIOLATION",
				"Mật khẩu phải có ít nhất 8 ký tự và không vượt quá 72 byte UTF-8.");
	}
}
