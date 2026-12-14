package mastercookvn.mastercookvn.contracts;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Map;
import java.util.StringJoiner;
import mastercookvn.mastercookvn.settings.BookingRules;

/**
 * Standard deposit, change, cancellation and compensation terms written into every contract from the parameters in
 * effect at issuance (TS02, TS06, TS11–TS14, TS25).
 */
final class ContractTerms {
	private ContractTerms() {
	}


	static String standard(BookingRules rules) {
		StringJoiner terms = new StringJoiner("\n");
		terms.add("1. Đặt cọc: khách xác nhận hợp đồng và đặt cọc tối thiểu " + percent(rules.minimumDepositRate())
				+ " tổng giá trị trong vòng " + rules.temporaryHoldHours()
				+ " giờ kể từ khi phát hành; quá hạn, hợp đồng hết hiệu lực và tài nguyên giữ tạm được nhả.");
		terms.add("2. Đổi món: chỉ được đổi khi còn ít nhất " + rules.dishChangeDeadlineDays()
				+ " ngày trước ngày tổ chức, không tăng số món.");
		terms.add("3. Đổi số bàn ăn: chỉ được đổi khi còn ít nhất " + rules.tableChangeDeadlineDays()
				+ " ngày trước ngày tổ chức; giảm không quá " + percent(rules.maximumTableReductionRate())
				+ " số bàn ký ban đầu.");
		terms.add("4. Hủy bữa: hoàn cọc theo số ngày còn lại trước ngày tổ chức: " + refundTiers(rules) + ".");
		terms.add("5. Bồi thường dụng cụ: hư hỏng và mất mát của từng loại không quá "
				+ percent(rules.compensationExemptLossRate())
				+ " số lượng xuất thì khách không phải bồi thường; vượt mức tính toàn bộ số hư, mất theo giá chốt trong hợp đồng.");
		return terms.toString();
	}


	private static String refundTiers(BookingRules rules) {
		StringJoiner tiers = new StringJoiner("; ");
		for (Map.Entry<Integer, BigDecimal> tier : rules.depositRefundTiers().entrySet()) {
			tiers.add("từ " + tier.getKey() + " ngày: hoàn " + percent(tier.getValue()));
		}
		return tiers.toString();
	}


	private static String percent(BigDecimal rate) {
		return rate.movePointRight(2).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString() + "%";
	}
}
