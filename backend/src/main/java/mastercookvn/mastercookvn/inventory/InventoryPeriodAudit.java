package mastercookvn.mastercookvn.inventory;

import java.util.Optional;
import java.util.UUID;
import mastercookvn.mastercookvn.application.BusinessClock;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Lazy
@Service
@Profile("!api-review")
public class InventoryPeriodAudit {
	private final InventoryPeriodEventRepository eventRepository;

	private final InventoryActors actors;

	private final BusinessClock clock;

	public InventoryPeriodAudit(InventoryPeriodEventRepository eventRepository, InventoryActors actors,
			BusinessClock clock) {
		this.eventRepository = eventRepository;
		this.actors = actors;
		this.clock = clock;
	}


	Optional<InventoryPeriodEvent> findByIdempotencyKey(UUID key) {
		return eventRepository.findByIdempotencyKey(key);
	}


	void closed(InventoryPeriod period, UUID idempotencyKey) {
		period.setClosedBy(actors.current());
		period.setClosedAt(clock.now());
		period.setCloseIdempotencyKey(idempotencyKey);
	}


	void record(InventoryPeriod period, InventoryPeriodEventType type, String reason, UUID idempotencyKey) {
		InventoryPeriodEvent event = new InventoryPeriodEvent();
		event.setPeriod(period);
		event.setEventType(type);
		event.setReason(reason.strip());
		event.setActor(actors.current());
		event.setOccurredAt(clock.now());
		event.setIdempotencyKey(idempotencyKey);
		eventRepository.save(event);
	}
}
