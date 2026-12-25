package mastercookvn.mastercookvn.attachments;

import static mastercookvn.mastercookvn.attachments.AttachmentDtos.*;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@SpringBootTest
@ActiveProfiles("integration-test")
class AttachmentServiceIT {
	@Autowired
	private AttachmentService service;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private TestActor actor;

	@MockitoBean
	private ObjectStorage storage;

	@Autowired
	private AttachmentReferences references;

	private final UUID firstActor = UUID.randomUUID();

	private final UUID secondActor = UUID.randomUUID();

	@BeforeEach
	void prepare() {
		for (UUID id : List.of(firstActor, secondActor)) {
			jdbc.update("""
					insert into accounts(id,phone,password_hash,display_name,status)
					values (?,?,'unused','Upload test','ACTIVE')
					""", id, id.toString());
		}
		actor.id = firstActor;
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(firstActor, null,
				List.of(new SimpleGrantedAuthority("ROLE_BRANCH_MANAGER"))));
	}


	@AfterEach
	void clean() {
		if (jdbc.queryForObject("select to_regclass('public.attachment_uploads') is not null", Boolean.class)) {
			jdbc.update("delete from attachment_uploads where uploaded_by_id in (?,?)", firstActor, secondActor);
		}
		jdbc.update("delete from attachments where uploaded_by_id in (?,?)", firstActor, secondActor);
		jdbc.update("delete from accounts where id in (?,?)", firstActor, secondActor);
		SecurityContextHolder.clearContext();
	}


	@Test
	void sameKeySameContentReturnsOneAttachment() {
		UUID key = UUID.randomUUID();
		doAnswer(call -> {
			assertThat(TransactionSynchronizationManager.isActualTransactionActive()).isFalse();
			assertThat(jdbc.queryForObject("select count(*) from attachment_uploads where uploaded_by_id = ?",
					Integer.class, firstActor)).isEqualTo(1);
			return null;
		}).when(storage).put(anyString(), any());
		var first = service.upload(key, AttachmentPurpose.DISH_IMAGE, png(1));
		var replay = service.upload(key, AttachmentPurpose.DISH_IMAGE, png(1));
		assertThat(replay).isEqualTo(first);
		assertThat(first.storageKey()).doesNotContain(firstActor.toString());
		assertThat(jdbc.queryForObject("select count(*) from attachments where uploaded_by_id = ?", Integer.class,
				firstActor)).isEqualTo(1);
		verify(storage, times(1)).put(eq(first.storageKey()), any());
	}


	@Test
	void sameKeyDifferentContentConflicts() {
		UUID key = UUID.randomUUID();
		service.upload(key, AttachmentPurpose.DISH_IMAGE, png(1));
		assertThatThrownBy(() -> service.upload(key, AttachmentPurpose.DISH_IMAGE, png(2)))
				.hasMessageContaining("nội dung khác");
		verify(storage, times(1)).put(anyString(), any());
	}


	@Test
	void purposeAndActorArePartOfReplayScope() {
		UUID key = UUID.randomUUID();
		var first = service.upload(key, AttachmentPurpose.DISH_IMAGE, png(1));
		assertThatThrownBy(() -> service.upload(key, AttachmentPurpose.PAYMENT_EVIDENCE, png(1)))
				.hasMessageContaining("nội dung khác");
		actor.id = secondActor;
		var second = service.upload(key, AttachmentPurpose.DISH_IMAGE, png(1));
		assertThat(second.id()).isNotEqualTo(first.id());
		assertThat(second.storageKey()).isNotEqualTo(first.storageKey());
	}


	@Test
	void objectFailureDoesNotExposeCompletedMetadata() {
		UUID key = UUID.randomUUID();
		doThrow(new IllegalStateException("Storage unavailable")).doNothing().when(storage).put(anyString(), any());
		assertThatThrownBy(() -> service.upload(key, AttachmentPurpose.DISH_IMAGE, png(1)))
				.hasMessageContaining("Storage unavailable");
		assertThat(jdbc.queryForObject("select count(*) from attachments where uploaded_by_id = ?", Integer.class,
				firstActor)).isZero();
		UUID pendingId = jdbc.queryForObject("select id from attachment_uploads where uploaded_by_id = ?", UUID.class,
				firstActor);
		assertThatThrownBy(() -> references.require(pendingId, AttachmentPurpose.DISH_IMAGE))
				.isInstanceOf(AttachmentNotFoundException.class);
		assertThatThrownBy(() -> service.attachment(pendingId)).isInstanceOf(AttachmentNotFoundException.class);
		String stableKey = jdbc.queryForObject("select storage_key from attachment_uploads where uploaded_by_id = ?",
				String.class, firstActor);
		var retried = service.upload(key, AttachmentPurpose.DISH_IMAGE, png(1));
		assertThat(retried.storageKey()).isEqualTo(stableKey);
		verify(storage, times(2)).put(eq(stableKey), any());
	}


	@Test
	void metadataFailureDoesNotClaimSuccessfulUpload() {
		UUID key = UUID.randomUUID();
		UUID conflictingMetadata = UUID.randomUUID();
		doAnswer(call -> {
			jdbc.update("""
					insert into attachments(id,storage_key,original_name,content_type,size,uploaded_by_id,uploaded_at)
					values (?,?,'conflict.png','image/png',9,?,now())
					""", conflictingMetadata, call.getArgument(0, String.class), firstActor);
			return null;
		}).when(storage).put(anyString(), any());
		assertThatThrownBy(() -> service.upload(key, AttachmentPurpose.DISH_IMAGE, png(1)))
				.isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
		assertThat(jdbc.queryForObject("""
				select attachment_id from attachment_uploads where uploaded_by_id = ?
				""", UUID.class, firstActor)).isNull();
		String stableKey = jdbc.queryForObject("select storage_key from attachment_uploads where uploaded_by_id = ?",
				String.class, firstActor);
		jdbc.update("delete from attachments where id = ?", conflictingMetadata);
		doNothing().when(storage).put(anyString(), any());
		assertThat(service.upload(key, AttachmentPurpose.DISH_IMAGE, png(1)).storageKey()).isEqualTo(stableKey);
	}


	@Test
	void nonexistentOrWrongPurposeReferenceRejected() {
		assertThatThrownBy(() -> references.require(UUID.randomUUID(), AttachmentPurpose.DISH_IMAGE))
				.isInstanceOf(AttachmentNotFoundException.class);
		var image = service.upload(UUID.randomUUID(), AttachmentPurpose.DISH_IMAGE, png(1));
		assertThat(references.require(image.id(), AttachmentPurpose.DISH_IMAGE).getId()).isEqualTo(image.id());
		assertThatThrownBy(() -> references.require(image.id(), AttachmentPurpose.SIGNED_CONTRACT))
				.isInstanceOf(IllegalArgumentException.class);
	}


	@Test
	void permissionsAndFileSignaturesAreValidatedBeforeWritingObjects() {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(firstActor, null,
				List.of(new SimpleGrantedAuthority("ROLE_CONSULTANT"))));
		assertThatThrownBy(() -> service.upload(UUID.randomUUID(), AttachmentPurpose.DISH_IMAGE, png(1)))
				.isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
		var evidence = service.upload(UUID.randomUUID(), AttachmentPurpose.SIGNED_CONTRACT, png(1));
		actor.id = secondActor;
		assertThatThrownBy(() -> service.attachment(evidence.id()))
				.isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
		byte[] bytes = "<script>invalid</script>".getBytes(java.nio.charset.StandardCharsets.UTF_8);
		assertThatThrownBy(() -> service.upload(UUID.randomUUID(), AttachmentPurpose.SIGNED_CONTRACT,
				new Upload("fake.png", "image/png", bytes.length, () -> new ByteArrayInputStream(bytes))))
				.isInstanceOf(IllegalArgumentException.class);
		verify(storage, times(1)).put(anyString(), any());
	}


	private static Upload png(int lastByte) {
		byte[] bytes = new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10, (byte) lastByte};
		return new Upload("image.png", "image/png", bytes.length, () -> new ByteArrayInputStream(bytes));
	}

	@TestConfiguration
	static class Configuration {
		@Bean
		@Primary
		TestActor uploadTestActor() {
			return new TestActor();
		}
	}

	static class TestActor implements CurrentAccount {
		private UUID id;

		@Override
		public Optional<UUID> accountId() {
			return Optional.ofNullable(id);
		}


		@Override
		public UUID requireAccountId() {
			return id;
		}
	}
}
