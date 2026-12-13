package mastercookvn.mastercookvn.accounts;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.AnnotationTransactionAttributeSource;
import org.springframework.transaction.interceptor.TransactionInterceptor;
import org.springframework.transaction.support.AbstractPlatformTransactionManager;
import org.springframework.transaction.support.DefaultTransactionStatus;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthenticationCleanupTransactionTest {
	@Test
	void childAndParentDeletionShareOneTransactionAndParentFailureRequestsRollback() {
		RefreshSessionRepository sessions = mock(RefreshSessionRepository.class);
		RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);
		AuthRateBuckets buckets = mock(AuthRateBuckets.class);
		RecordingTransactions transactions = new RecordingTransactions();
		ProxyFactory factory = new ProxyFactory(new ExpiredAuthenticationCleanup(sessions, tokens, buckets));
		factory.addAdvice(new TransactionInterceptor(transactions, new AnnotationTransactionAttributeSource()));
		ExpiredAuthenticationCleanup cleanup = (ExpiredAuthenticationCleanup) factory.getProxy();
		OffsetDateTime now = OffsetDateTime.parse("2026-12-13T12:00:00Z");
		RefreshSession expired = spy(new RefreshSession());
		doReturn(UUID.randomUUID()).when(expired).getId();
		expired.setExpiresAt(now);
		when(sessions.findExpiredForCleanup(now, 500)).thenAnswer(invocation -> {
			assertThat(transactions.active).isTrue();
			return List.of(expired);
		});
		when(tokens.deleteForFamilies(anyList())).thenAnswer(invocation -> {
			assertThat(transactions.active).isTrue();
			return 3;
		});
		when(sessions.deleteExpiredFamilies(anyList(), eq(now))).thenAnswer(invocation -> {
			assertThat(transactions.active).isTrue();
			return 1;
		});
		assertThat(cleanup.deleteExpiredBatch(now, 500)).isEqualTo(1);
		assertThat(transactions.commits).isEqualTo(1);
		assertThat(transactions.active).isFalse();

		doThrow(new IllegalStateException("parent deletion failed")).when(sessions).deleteExpiredFamilies(anyList(),
				eq(now));
		assertThatIllegalStateException().isThrownBy(() -> cleanup.deleteExpiredBatch(now, 500));
		assertThat(transactions.commits).isEqualTo(1);
		assertThat(transactions.rollbacks).isEqualTo(1);
		assertThat(transactions.begins).isEqualTo(2);
		assertThat(transactions.active).isFalse();
	}

	private static final class RecordingTransactions extends AbstractPlatformTransactionManager {
		private boolean active;

		private int begins;

		private int commits;

		private int rollbacks;

		@Override
		protected Object doGetTransaction() {
			return new Object();
		}


		@Override
		protected void doBegin(Object transaction, TransactionDefinition definition) {
			active = true;
			begins++;
		}


		@Override
		protected void doCommit(DefaultTransactionStatus status) {
			commits++;
		}


		@Override
		protected void doRollback(DefaultTransactionStatus status) {
			rollbacks++;
		}


		@Override
		protected void doCleanupAfterCompletion(Object transaction) {
			active = false;
		}
	}
}
