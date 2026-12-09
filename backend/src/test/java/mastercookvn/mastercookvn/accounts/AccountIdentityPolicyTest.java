package mastercookvn.mastercookvn.accounts;

import mastercookvn.mastercookvn.application.ApplicationException;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class AccountIdentityPolicyTest {
	@Test
	void normalizesSupportedPhoneFormatsWithoutChangingCanonicalDigits() {
		for (String raw : new String[]{"0901234567", "+84 (901) 234-567", "0084 (901) 234-567", " \t0901 234-567\n"}) {
			assertThat(AccountIdentityPolicy.normalizePhone(raw)).isEqualTo("0901234567");
		}
		assertThat(AccountIdentityPolicy.normalizePhone("01234567890")).isEqualTo("01234567890");
	}


	@Test
	void rejectsMalformedPhonesWithSafeTypedInputErrors() {
		for (String raw : new String[]{null, "", " \t ", "not a phone", "901234567", "+1 901234567", "090123456",
				"090123456789", "090123456a", "０９０１２３４５６７"}) {
			assertThatThrownBy(() -> AccountIdentityPolicy.normalizePhone(raw))
					.isInstanceOfSatisfying(InvalidPhoneException.class, error -> {
						assertThat(error.kind()).isEqualTo(ApplicationException.Kind.INVALID_INPUT);
						assertThat(error.code()).isEqualTo("INVALID_PHONE");
					});
		}
	}


	@Test
	void acceptsPasswordsAtBothLengthBoundariesWithoutCompositionRequirements() {
		for (String raw : new String[]{"abcdefgh", "a".repeat(72), "ế".repeat(24), "😀".repeat(8), " abcdef ",
				"e\u0301".repeat(4)}) {
			assertThatCode(() -> AccountIdentityPolicy.validateNewPassword(raw)).doesNotThrowAnyException();
		}
	}


	@Test
	void rejectsPasswordsOutsideCodePointOrUtf8ByteLimits() {
		for (String raw : new String[]{null, "", "abcdefg", "a".repeat(73), "ế".repeat(25), "😀".repeat(4),
				"😀".repeat(19)}) {
			assertThatThrownBy(() -> AccountIdentityPolicy.validateNewPassword(raw))
					.isInstanceOfSatisfying(PasswordPolicyViolationException.class, error -> {
						assertThat(error.kind()).isEqualTo(ApplicationException.Kind.INVALID_INPUT);
						assertThat(error.code()).isEqualTo("PASSWORD_POLICY_VIOLATION");
						assertThat(error.getMessage()).doesNotContain("abcdefg", "😀", "ế");
					});
		}
	}
}
