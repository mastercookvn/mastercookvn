package mastercookvn.mastercookvn.attachments;

import java.util.UUID;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import mastercookvn.mastercookvn.api.*;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import static mastercookvn.mastercookvn.api.ApiTypes.Role.*;
import static mastercookvn.mastercookvn.attachments.AttachmentDtos.*;

@RestController
@Profile({"api-review", "api"})
@RequestMapping("/api/v1/attachments")
@Tag(name = "11. Attachments")
public class AttachmentController {
	private final AttachmentOperations service;

	public AttachmentController(AttachmentOperations service) {
		this.service = service;
	}


	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.CREATED)
	@Operation(summary = "Upload an image or document to the public bucket", description = "Access depends on purpose: images for managers, signed documents for consultants, payment/refund evidence for accountants. JPEG/PNG/WebP images or JPEG/PNG/PDF documents, up to 10 MiB. File signatures are checked. WARNING: the public bucket allows anyone with the URL to access the file, including signed documents and evidence. Only metadata and storage keys are persisted, not URLs. api-review does not write files.")
	@ApiAccess(value = {CONSULTANT, ACCOUNTANT,
			BRANCH_MANAGER}, rules = "UC-DM-01; UC-HD-02; UC-HD-04; UC-HD-05; UC-HD-07; attachment architecture")
	public AttachmentView upload(@RequestHeader("Idempotency-Key") UUID idempotencyKey,
			@RequestParam AttachmentPurpose purpose,
			@Parameter(description = "Binary file. Size and media type limits are technical proposals, not business settings.") @RequestPart MultipartFile file) {
		return service.upload(idempotencyKey, purpose,
				new Upload(file.getOriginalFilename(), file.getContentType(), file.getSize(), file.getResource()));
	}


	@GetMapping("/{attachmentId}")
	@Operation(summary = "Get attachment metadata", description = "Available to the uploader or a manager. Referencing workflows separately validate purpose and record permissions. Metadata authorization does not make a public bucket URL private.")
	@ApiAccess(value = {CUSTOMER, CONSULTANT,
			ACCOUNTANT}, owner = true, rules = "BR02; BR08; BR11; attachment architecture")
	public AttachmentView attachment(@PathVariable UUID attachmentId) {
		return service.attachment(attachmentId);
	}
}
