package mastercookvn.mastercookvn.accounts;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

class AuthRateLimitTransactionTest {
	@Test
	void quotaCommitsIndependentlyBeforeTheAuthenticationTransactionRollsBack() {
		var transactions = new RecordingTransactions();
		var buckets = mock(AuthRateBuckets.class);
		var states = new ArrayList<Object>();
		when(buckets.increment(anyString(), any(), anyLong())).thenAnswer(call -> {
			states.add(transactions.current.get());
			return 1L;
		});
		var limits = proxy(buckets, transactions);
		var outerState = new Object[1];
		assertThatThrownBy(() -> new TransactionTemplate(transactions).execute(status -> {
			outerState[0] = transactions.current.get();
			limits.consume(AuthRateLimitService.Operation.LOGIN, "192.0.2.1", null);
			assertThat(transactions.current.get()).isSameAs(outerState[0]);
			limits.consumeLoginPhone("0901234567");
			throw new InvalidCredentialsException();
		})).isInstanceOf(InvalidCredentialsException.class);
		assertThat(states).hasSize(2).doesNotContain(outerState[0]);
		assertThat(states.get(0)).isNotSameAs(states.get(1));
		assertThat(transactions.committed).containsExactlyElementsOf(states);
		assertThat(transactions.rolledBack).containsExactly(outerState[0]);
		assertThat(transactions.current.get()).isNull();
	}


	@Test
	void expectedRateLimitFailureCommitsButStorageFailureRollsBack() {
		var transactions = new RecordingTransactions();
		var buckets = mock(AuthRateBuckets.class);
		var limits = proxy(buckets, transactions);
		when(buckets.increment(anyString(), any(), anyLong())).thenReturn(31L);
		assertThatThrownBy(() -> limits.consume(AuthRateLimitService.Operation.LOGIN, "192.0.2.1", null))
				.isInstanceOf(AuthenticationRateLimitedException.class);
		assertThat(transactions.committed).hasSize(1);
		assertThat(transactions.rolledBack).isEmpty();
		when(buckets.increment(anyString(), any(), anyLong())).thenThrow(new IllegalStateException("storage failure"));
		assertThatThrownBy(() -> limits.consumeLoginPhone("0901234567")).isInstanceOf(IllegalStateException.class);
		assertThat(transactions.committed).hasSize(1);
		assertThat(transactions.rolledBack).hasSize(1);
	}


	private AuthRateLimitService proxy(AuthRateBuckets buckets, RecordingTransactions transactions) {
		var policy = AuthRateLimitPolicy.builder().secret(Base64.getEncoder().encodeToString(new byte[32]))
				.windowSeconds(60).loginIp(30).loginPhone(10).registrationIp(5).refreshIp(60).logoutIp(60).build();
		var target = new AuthRateLimitService(buckets,
				Clock.fixed(Instant.parse("2026-12-12T12:00:01Z"), ZoneOffset.UTC), policy);
		var factory = new ProxyFactory(target);
		factory.setProxyTargetClass(true);
		factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
		return (AuthRateLimitService) factory.getProxy();
	}

	private static final class RecordingTransactions extends AbstractPlatformTransactionManager {
		private final ThreadLocal<Object> current = new ThreadLocal<>();

		private final List<Object> committed = new ArrayList<>();

		private final List<Object> rolledBack = new ArrayList<>();

		@Override
		protected Object doGetTransaction() {
			return new Handle(current.get());
		}


		@Override
		protected boolean isExistingTransaction(Object transaction) {
			return ((Handle) transaction).state != null;
		}


		@Override
		protected void doBegin(Object transaction, TransactionDefinition definition) {
			var handle = (Handle) transaction;
			handle.state = new Object();
			current.set(handle.state);
		}


		@Override
		protected Object doSuspend(Object transaction) {
			var handle = (Handle) transaction;
			var state = handle.state;
			handle.state = null;
			current.remove();
			return state;
		}


		@Override
		protected void doResume(Object transaction, Object resources) {
			((Handle) transaction).state = resources;
			current.set(resources);
		}


		@Override
		protected void doCommit(DefaultTransactionStatus status) {
			committed.add(((Handle) status.getTransaction()).state);
		}


		@Override
		protected void doRollback(DefaultTransactionStatus status) {
			rolledBack.add(((Handle) status.getTransaction()).state);
		}


		@Override
		protected void doCleanupAfterCompletion(Object transaction) {
			current.remove();
		}
	}

	private static final class Handle {
		private Object state;

		private Handle(Object state) {
			this.state = state;
		}
	}
}
