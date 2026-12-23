package mastercookvn.mastercookvn.api;

import java.util.Arrays;
import java.util.List;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import mastercookvn.mastercookvn.api.ApiTypes.Role;
import mastercookvn.mastercookvn.security.ApiRoles;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
@Profile("api")
public class ApiDocumentationConfiguration {
	@Bean
	OpenAPI applicationOpenApi() {
		return new OpenAPI().info(new Info().title("MasterCookVN API").version("1.0").description("""
				Live database-backed API. Requests execute real business operations and persist changes.
				Use a demo role button or authorize with a JWT access token.
				Demo login grants the configured account's actual permissions, including write access.
				Roles and account status are reloaded on bearer requests; customer records remain owner-scoped.
				""")).components(new Components().addSecuritySchemes("bearerAuth",
				new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
	}


	@Bean
	OperationCustomizer applicationOperationCustomizer() {
		return (operation, method) -> {
			ApiAccess access = method.getMethodAnnotation(ApiAccess.class);
			if (access != null) {
				documentAccess(operation, access, false);
			}
			return operation;
		};
	}


	static void documentAccess(Operation operation, ApiAccess access, boolean review) {
		operation.addExtension("x-business-rules", access.rules());
		operation.addExtension("x-owner-scope", access.owner());
		var effectiveRoles = ApiRoles.effectiveRoles(access.value());
		List<String> roles = Arrays.stream(Role.values()).filter(effectiveRoles::contains).map(Enum::name).toList();
		operation.addExtension("x-roles", roles);
		operation.setDescription((operation.getDescription() == null ? "" : operation.getDescription() + "\n\n")
				+ (review ? "**Planned access:** " : "**Access:** ")
				+ (roles.isEmpty() ? "No access token required" : String.join(", ", roles))
				+ (access.owner() ? ". Customers may only access their own records." : "."));
		if (!roles.isEmpty()) {
			operation.setSecurity(List.of(new SecurityRequirement().addList("bearerAuth")));
		}
	}
}
