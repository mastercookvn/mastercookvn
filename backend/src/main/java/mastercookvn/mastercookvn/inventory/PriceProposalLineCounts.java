package mastercookvn.mastercookvn.inventory;

import java.util.UUID;

record PriceProposalLineCounts(UUID batchId, long totalLines, long processedLines) {
}
