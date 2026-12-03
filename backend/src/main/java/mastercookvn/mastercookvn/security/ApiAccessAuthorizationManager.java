package mastercookvn.mastercookvn.security;

import java.util.function.Supplier;
import mastercookvn.mastercookvn.api.ApiAccess;
import org.aopalliance.intercept.MethodInvocation;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.AuthenticationTrustResolverImpl;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.core.Authentication;

public final class ApiAccessAuthorizationManager implements AuthorizationManager<MethodInvocation> {
	@Override
	public AuthorizationDecision authorize(Supplier<? extends Authentication> authentication,
			MethodInvocation invocation) {
		var method = AopUtils.getMostSpecificMethod(invocation.getMethod(), invocation.getThis().getClass());
		ApiAccess access = AnnotatedElementUtils.findMergedAnnotation(method, ApiAccess.class);
		if (access != null && access.value().length == 0) {
			return new AuthorizationDecision(true);
		}
		Authentication current = authentication.get();
		if (!new AuthenticationTrustResolverImpl().isAuthenticated(current)) {
			throw new AuthenticationCredentialsNotFoundException("Authentication required");
		}
		return new AuthorizationDecision(access != null && ApiRoles.allows(current, access.value()));
	}
}
