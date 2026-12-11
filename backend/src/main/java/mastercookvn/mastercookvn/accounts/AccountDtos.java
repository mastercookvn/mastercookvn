package mastercookvn.mastercookvn.accounts;

import java.util.Set;
import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import mastercookvn.mastercookvn.api.ApiTypes.Role;

public final class AccountDtos {
	private AccountDtos() {
	}
	public record RegisterCustomer(@NotBlank String name,
			@Schema(example = "0901234567", description = "Vietnamese phone number. Normalized and linked to the matching customer profile. No OTP.") @NotBlank String phone,
			@Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) @NotBlank String password) {
	}
	public record SignIn(@NotBlank String phone,
			@Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) @NotBlank String password) {
	}
	public enum TokenType {
		Bearer
	}
	public record LoginTokens(String accessToken, TokenType tokenType, long expiresIn,
			@Schema(description = "Opaque single-use refresh credential. Never log it or persist it in browser localStorage.") String refreshToken,
			AccountView account) {
	}
	public record RefreshCredentials(@NotBlank @jakarta.validation.constraints.Size(max = 128) String refreshToken) {
	}
	public record ChangePassword(
			@Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) @NotBlank String currentPassword,
			@Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) @NotBlank String newPassword) {
	}
	public record AccountView(UUID id, String displayName, String phone, Set<Role> roles, boolean locked,
			UUID customerId, UUID staffId) {
	}
	@Builder
	public record CreateInternalAccount(@NotBlank String displayName, @NotBlank String phone,
			@Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) @NotBlank String temporaryPassword,
			@Schema(description = "Internal roles only. This endpoint cannot grant the CUSTOMER role.") @NotEmpty Set<@NotNull Role> roles,
			UUID staffId) {
	}
	@Builder
	public record UpdateAccount(@NotBlank String displayName, @NotBlank String phone, @NotNull Set<@NotNull Role> roles,
			UUID staffId) {
	}
	public record AccountLock(@NotNull Boolean locked) {
	}
	public record ResetPassword(
			@Schema(format = "password", accessMode = Schema.AccessMode.WRITE_ONLY) @NotBlank String temporaryPassword) {
	}
	public record CustomerView(UUID id, String name, String phone, String contactAddress, String notes) {
	}
}
