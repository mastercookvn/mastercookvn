package mastercookvn.mastercookvn.staffing;

import java.time.OffsetDateTime;
import java.time.LocalDate;
import java.util.UUID;
import jakarta.validation.constraints.*;
import mastercookvn.mastercookvn.api.ApiTypes.*;
import org.springframework.format.annotation.DateTimeFormat;
import static org.springframework.format.annotation.DateTimeFormat.ISO.DATE;

public final class StaffingDtos {
	public record StaffFilter(String q, StaffPosition position, StaffType type, Boolean active) {
	}

	public record AssignmentFilter(@NotNull @DateTimeFormat(iso = DATE) LocalDate from,
			@NotNull @DateTimeFormat(iso = DATE) LocalDate to, UUID staffId, UUID mealId, Boolean cancelled) {
	}

	private StaffingDtos() {
	}
	public record StaffInput(@NotBlank String name, @NotBlank String phone, @NotNull StaffType type,
			@NotNull StaffPosition position, @NotNull Boolean active) {
	}
	public record StaffView(UUID id, String name, String phone, StaffType type, StaffPosition position,
			boolean active) {
	}
	public record AssignmentInput(@NotNull UUID staffId, @NotNull StaffPosition position, String task,
			@NotNull OffsetDateTime startsAt, @NotNull OffsetDateTime endsAt) {
	}
	public record AssignmentView(UUID id, UUID mealId, UUID staffId, String staffName, StaffPosition position,
			String task, OffsetDateTime startsAt, OffsetDateTime endsAt, boolean cancelled, UUID assignedById) {
	}
	public record ProgressInput(@NotNull MealProgress action) {
	}
	public record MealProgressView(UUID mealId, MealStatus status, UUID updatedById, OffsetDateTime updatedAt) {
	}
}
