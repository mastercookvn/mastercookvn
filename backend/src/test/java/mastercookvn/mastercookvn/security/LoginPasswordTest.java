package mastercookvn.mastercookvn.security;

import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

class LoginPasswordTest {
	@Test
	void encoderVerifiesHashesAndRejectsPlaintextStorage() {
		var passwords = new LoginConfiguration().passwordEncoder();
		String encoded = passwords.encode("a private password");
		assertThat(encoded).startsWith("{bcrypt}").doesNotContain("a private password");
		assertThat(passwords.matches("a private password", encoded)).isTrue();
		assertThat(passwords.matches("wrong", encoded)).isFalse();
		assertThatThrownBy(() -> passwords.matches("plaintext", "{noop}plaintext"))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> passwords.matches("plaintext", "plaintext"))
				.isInstanceOf(IllegalArgumentException.class);
	}
}
