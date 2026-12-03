package mastercookvn.mastercookvn.security;

import org.springframework.aop.Advisor;
import org.springframework.aop.support.annotation.AnnotationMatchingPointcut;
import org.springframework.aop.support.ComposablePointcut;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.context.annotation.Role;
import org.springframework.security.authorization.method.AuthorizationManagerBeforeMethodInterceptor;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.savedrequest.NullRequestCache;
import org.springframework.stereotype.Controller;
import tools.jackson.databind.json.JsonMapper;
import static org.springframework.security.config.Customizer.withDefaults;

@Configuration
@Profile("!api-review")
@EnableMethodSecurity(prePostEnabled = false)
public class ApiSecurityConfiguration {
	@Bean
	@Role(BeanDefinition.ROLE_INFRASTRUCTURE)
	static Advisor apiAccessAdvisor() {
		var pointcut = new ComposablePointcut(new AnnotationMatchingPointcut(Controller.class, true))
				.intersection(type -> type.getPackageName().startsWith("mastercookvn.mastercookvn."));
		return new AuthorizationManagerBeforeMethodInterceptor(pointcut, new ApiAccessAuthorizationManager());
	}


	@Bean
	SecurityFilterChain applicationSecurity(HttpSecurity http, JsonMapper mapper) throws Exception {
		SecurityProblemHandler problems = new SecurityProblemHandler(mapper);
		return http.cors(withDefaults())
				.authorizeHttpRequests(auth -> auth.requestMatchers("/api/v1/**").permitAll().anyRequest().denyAll())
				.exceptionHandling(errors -> errors.authenticationEntryPoint(problems).accessDeniedHandler(problems))
				.csrf(withDefaults()).requestCache(cache -> cache.requestCache(new NullRequestCache()))
				.formLogin(form -> form.disable()).httpBasic(basic -> basic.disable())
				.logout(logout -> logout.disable()).build();
	}
}
