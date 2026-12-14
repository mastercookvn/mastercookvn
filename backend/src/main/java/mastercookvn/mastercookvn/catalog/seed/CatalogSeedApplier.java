package mastercookvn.mastercookvn.catalog.seed;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("seed-catalog")
@ConditionalOnProperty(prefix = "app.seed.catalog", name = "apply", havingValue = "true")
public class CatalogSeedApplier {
	private final CatalogSeedStore store;

	public CatalogSeedApplier(CatalogSeedStore store) {
		this.store = store;
	}


	@Transactional(propagation = Propagation.REQUIRES_NEW, isolation = Isolation.READ_COMMITTED, timeout = 60)
	public CatalogSeedResult apply(ValidatedCatalogSeed dataset) {
		store.lockGuard();
		var run = store.findRun(dataset.family());
		var status = CatalogSeedResult.Status.ALREADY_APPLIED;
		if (run.isPresent()) {
			if (!run.get().version().equals(dataset.version())) {
				throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.UPGRADE_UNSUPPORTED);
			}
			if (!run.get().checksum().equals(dataset.checksum())) {
				throw new CatalogSeedConflictException(CatalogSeedConflictException.Reason.CHECKSUM_CONFLICT);
			}
		} else {
			store.lockCatalog();
			store.assertNoCollisions(dataset);
			store.insertCatalog(dataset);
			store.insertRun(dataset);
			status = CatalogSeedResult.Status.APPLIED;
		}
		return CatalogSeedResult.builder().status(status).version(dataset.version()).checksum(dataset.checksum())
				.counts(dataset.counts()).build();
	}
}
