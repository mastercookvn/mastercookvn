package mastercookvn.mastercookvn.inventory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Creates the month's price proposal batch shortly after midnight on the 1st
 * (Vietnam time).
 */
@Component
@Profile("api")
class PriceProposalScheduler {
	private static final Logger log = LoggerFactory.getLogger(PriceProposalScheduler.class);

	private final ObjectProvider<PriceProposalService> proposals;

	PriceProposalScheduler(ObjectProvider<PriceProposalService> proposals) {
		this.proposals = proposals;
	}


	@Scheduled(cron = "0 5 0 1 * *", zone = "Asia/Ho_Chi_Minh")
	void createMonthlyBatch() {
		var batch = proposals.getObject().ensureCurrent(PriceProposalSource.SCHEDULED);
		log.info("Price proposal batch {} ready for {} with {} lines", batch.id(), batch.month(), batch.totalLines());
	}
}
