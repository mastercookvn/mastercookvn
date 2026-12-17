package mastercookvn.mastercookvn.api;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.security.ApiRoles;
import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@Profile("api-review")
public class ApiReviewConfiguration {
	@Bean
	SecurityFilterChain apiReviewSecurity(HttpSecurity http, Environment environment) throws Exception {
		if (environment.acceptsProfiles(Profiles.of("api"))) {
			throw new IllegalStateException("api and api-review profiles must not be combined");
		}
		return http.cors(withDefaults()).authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
				.csrf(csrf -> csrf.disable()).build();
	}


	@Bean
	OpenAPI reviewOpenApi() {
		return new OpenAPI()
				.info(new Info().title("MasterCookVN — API contract review").version("0.1.0-draft").description(
						"""
								**CONTRACT REVIEW ONLY — NOT FOR PRODUCTION.**
								Valid requests return 501. Documented 2xx responses describe intended behavior.
								Authentication, authorization, persistence, pricing, and resource checks are not implemented.
								Permissions are the union of assigned roles; branch managers inherit all internal permissions.
								Customers must be scoped to their own records when authorization is implemented.
								The api profile uses JWT bearer access tokens and rotating refresh tokens returned in JSON.
								Review mode does not issue or validate tokens. No OTP or email flow.

								IDs are UUIDs. Dates use ISO-8601; timestamps include an offset, such as +07:00.
								Monthly periods use YYYY-MM in Asia/Ho_Chi_Minh.
								VND amounts are integers represented by BigDecimal; ingredient unit prices, quantities, and ratios may be fractional.
								Ratios use decimal notation: 0.5 = 50%. Customer requests cannot set calculated totals, actors, or payment statuses.
								Lists use page=0, size=20 (1–100), and sort=field,asc|desc, with id as a stable tie-breaker.
								Idempotency-Key is scoped to the account and operation: the same key and body replay the result;
								the same key with a different body returns 409. Key storage is not implemented.
								Bean Validation currently checks request shape only; business settings and cross-field rules are checked later.
								"""))
				.components(new Components().addSecuritySchemes("bearerAuth",
						new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
								.description("JWT access token. api-review does not authenticate requests.")));
	}


	@Bean
	OperationCustomizer reviewOperationCustomizer() {
		return (operation, method) -> {
			ApiAccess access = method.getMethodAnnotation(ApiAccess.class);
			if (access == null) {
				return operation;
			}
			operation.addExtension("x-business-rules", access.rules());
			operation.addExtension("x-owner-scope", access.owner());
			operation.addExtension("x-implementation-status", "CONTRACT_ONLY");
			var effectiveRoles = ApiRoles.effectiveRoles(access.value());
			List<String> roles = Arrays.stream(Role.values()).filter(effectiveRoles::contains).map(Enum::name).toList();
			operation.addExtension("x-roles", roles);
			operation.setDescription((operation.getDescription() == null ? "" : operation.getDescription() + "\n\n")
					+ "**Planned access:** " + (roles.isEmpty() ? "No access token required" : String.join(", ", roles))
					+ (access.owner() ? ". Customers may only access their own records." : "."));
			if (!roles.isEmpty()) {
				operation.setSecurity(List.of(new SecurityRequirement().addList("bearerAuth")));
			}
			addErrorResponses(operation, !roles.isEmpty());
			return operation;
		};
	}


	private static void addErrorResponses(io.swagger.v3.oas.models.Operation operation,
			boolean requiresAuthentication) {
		Map<String, String> errors = Map.of("400", "Invalid input, format, or business setting", "401",
				"Authentication required (planned)", "403", "Insufficient permissions or record ownership (planned)",
				"404", "Record not found (planned)", "409",
				"State, resource, or duplicate transaction conflict (planned)", "501",
				"Business operation not implemented (actual response)", "500",
				"Unexpected server failure; internal diagnostics are not exposed");
		errors.forEach((code, description) -> {
			if (requiresAuthentication || (!code.equals("401") && !code.equals("403"))) {
				operation.getResponses().addApiResponse(code,
						new ApiResponse().description(description).content(new Content().addMediaType(
								"application/problem+json",
								new MediaType().schema(new Schema<>().$ref("#/components/schemas/ApiProblem")))));
			}
		});
	}


	@Bean
	org.springdoc.core.customizers.OpenApiCustomizer problemSchema() {
		return api -> io.swagger.v3.core.converter.ModelConverters.getInstance().readAll(ApiTypes.ApiProblem.class)
				.forEach(api.getComponents()::addSchemas);
	}
}
