package mastercookvn.mastercookvn.security;

import mastercookvn.mastercookvn.accounts.AuthRateLimitService;
import mastercookvn.mastercookvn.api.AuthenticationRateLimitFilter;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.aop.Advisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.aop.support.ComposablePointcut;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Role;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Controller;
import tools.jackson.databind.json.JsonMapper;
import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@ConditionalOnWebApplication
@Profile("!api-review")
@EnableMethodSecurity(prePostEnabled = false)
public class ApiSecurityConfiguration {
	private final JsonMapper mapper;

	public ApiSecurityConfiguration(JsonMapper mapper) {
		this.mapper = mapper;
	}


	@Bean
	@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
	static Advisor apiAccessAdvisor() {
		var pointcut = new ComposablePointcut(new AnnotationMatchingPointcut(Controller.class, true))
				.intersection(type -> type.getPackageName().startsWith("mastercookvn.mastercookvn."));
		return new AuthorizationManagerBeforeMethodInterceptor(pointcut, new ApiAccessAuthorizationManager());
	}


	@Bean
	@Profile("api")
	SecurityFilterChain applicationSecurity(HttpSecurity http, JwtDecoder decoder, CurrentAccountJwtConverter converter,
			AuthRateLimitService limits) throws Exception {
		SecurityProblemHandler problems = new SecurityProblemHandler(mapper);
		return http.cors(withDefaults())
				.addFilterBefore(new AuthenticationRateLimitFilter(limits, mapper),
						BearerTokenAuthenticationFilter.class)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/api/v1/**", "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html",
								"/swagger-ui/**", "/swagger-demo.js", "/swagger-demo.css")
						.permitAll().anyRequest().denyAll())
				.exceptionHandling(errors -> errors.authenticationEntryPoint(problems).accessDeniedHandler(problems))
				.csrf(csrf -> csrf.disable())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
				.requestCache(cache -> cache.requestCache(new NullRequestCache()))
				.oauth2ResourceServer(
						resource -> resource.jwt(jwt -> jwt.decoder(decoder).jwtAuthenticationConverter(converter))
								.authenticationEntryPoint(problems).accessDeniedHandler(problems))
				.formLogin(form -> form.disable()).httpBasic(basic -> basic.disable())
				.logout(logout -> logout.disable()).build();
	}


	@Bean
	@Profile("!api & !api-review")
	SecurityFilterChain inactiveSecurity(HttpSecurity http) throws Exception {
		var problems = new SecurityProblemHandler(mapper);
		return http.authorizeHttpRequests(auth -> auth.anyRequest().denyAll())
				.exceptionHandling(errors -> errors.authenticationEntryPoint(problems).accessDeniedHandler(problems))
				.build();
	}
}
