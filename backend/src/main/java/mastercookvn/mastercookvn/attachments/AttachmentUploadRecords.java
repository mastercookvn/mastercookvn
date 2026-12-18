package mastercookvn.mastercookvn.attachments;

import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import static mastercookvn.mastercookvn.attachments.AttachmentDtos.*;

@Lazy
@Component
@Profile("!api-review")
public class AttachmentUploadRecords {
	private final JdbcTemplate jdbc;

	private final TransactionTemplate transactions;

	public AttachmentUploadRecords(JdbcTemplate jdbc, PlatformTransactionManager manager) {
		this.jdbc = jdbc;
		this.transactions = new TransactionTemplate(manager);
		this.transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
	}


	Intent begin(Request request) {
		return transactions.execute(status -> {
			UUID id = UUID.randomUUID();
			var upload = request.content().upload();
			jdbc.update("""
					insert into attachment_uploads(id,uploaded_by_id,request_key,purpose,content_digest,
						storage_key,original_name,content_type,size,created_at)
					values (?,?,?,?,?,?,?,?,?,?)
					on conflict (uploaded_by_id,request_key) do nothing
					""", id, request.actor(), request.key(), request.purpose().name(), request.content().digest(),
					"uploads/" + id, upload.originalName(), upload.contentType(), upload.size(), request.now());
			Intent intent = jdbc
					.query("""
							select * from attachment_uploads where uploaded_by_id = ? and request_key = ? for update
							""",
							(row, index) -> new Intent(row.getObject("id", UUID.class),
									row.getObject("uploaded_by_id", UUID.class),
									AttachmentPurpose.valueOf(row.getString("purpose")),
									row.getString("content_digest"), row.getString("storage_key"),
									new Metadata(row.getString("original_name"), row.getString("content_type"),
											row.getLong("size")),
									row.getObject("attachment_id", UUID.class),
									row.getObject("created_at", OffsetDateTime.class)),
							request.actor(), request.key())
					.getFirst();
			var metadata = intent.metadata();
			if (intent.purpose() != request.purpose() || !intent.digest().equals(request.content().digest())
					|| !metadata.equals(new Metadata(upload.originalName(), upload.contentType(), upload.size()))) {
				throw new AttachmentConflictException();
			}
			return intent;
		});
	}


	UUID complete(Intent intent) {
		return transactions.execute(status -> {
			var completed = jdbc.query("""
					select attachment_id from attachment_uploads where id = ? for update
					""", (row, index) -> row.getObject("attachment_id", UUID.class), intent.id());
			if (completed.getFirst() != null) {
				return completed.getFirst();
			}
			var metadata = intent.metadata();
			jdbc.update(
					"""
							insert into attachments(id,storage_key,original_name,content_type,size,uploaded_by_id,uploaded_at,purpose)
							values (?,?,?,?,?,?,?,?)
							""",
					intent.id(), intent.storageKey(), metadata.name(), metadata.type(), metadata.size(), intent.actor(),
					intent.createdAt(), intent.purpose().name());
			jdbc.update("update attachment_uploads set attachment_id = ? where id = ?", intent.id(), intent.id());
			return intent.id();
		});
	}


	AttachmentView view(UUID id, AttachmentUrls urls) {
		var found = jdbc.query("select * from attachments where id = ?", (row, index) -> {
			var attachment = new Attachment();
			attachment.setStorageKey(row.getString("storage_key"));
			return new AttachmentView(row.getObject("id", UUID.class), attachment.getStorageKey(),
					row.getString("original_name"), row.getString("content_type"), row.getLong("size"),
					row.getObject("uploaded_by_id", UUID.class), row.getObject("uploaded_at", OffsetDateTime.class),
					urls.urlFor(attachment));
		}, id);
		return found.stream().findFirst().orElseThrow(AttachmentNotFoundException::new);
	}

	record Request(UUID actor, UUID key, AttachmentPurpose purpose, ValidatedUpload content, OffsetDateTime now) {
	}

	record Metadata(String name, String type, long size) {
	}

	record Intent(UUID id, UUID actor, AttachmentPurpose purpose, String digest, String storageKey, Metadata metadata,
			UUID attachmentId, OffsetDateTime createdAt) {
	}
}
