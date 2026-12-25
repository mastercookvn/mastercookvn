package mastercookvn.mastercookvn.contracts;

import static mastercookvn.mastercookvn.contracts.ContractDtos.*;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.util.HexFormat;
import java.util.Objects;
import java.util.UUID;
import mastercookvn.mastercookvn.booking.BookingDtos.PriceBreakdown;
import mastercookvn.mastercookvn.booking.BookingDtos.MealDishView;
import mastercookvn.mastercookvn.api.ApiTypes.AddendumStatus;
import mastercookvn.mastercookvn.api.ApiTypes.ConfirmationMethod;
import mastercookvn.mastercookvn.booking.BookingConflictException;
import mastercookvn.mastercookvn.booking.BookingNotFoundException;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Lazy
@Component
@Profile("!api-review")
public class AddendumStore {
	private final JdbcTemplate jdbc;

	private final JsonMapper json;

	public AddendumStore(JdbcTemplate jdbc, JsonMapper json) {
		this.jdbc = jdbc;
		this.json = json;
	}


	public UUID replay(Request request) {
		var fingerprint = digest(request.meal() + ":" + json.writeValueAsString(request.input()));
		jdbc.update("""
				insert into addendum_requests(actor_id,request_key,meal_id,fingerprint) values (?,?,?,?)
				on conflict(actor_id,request_key) do nothing
				""", request.actor(), request.key(), request.meal(), fingerprint);
		return jdbc.queryForObject("""
				select fingerprint,addendum_id from addendum_requests where actor_id = ? and request_key = ? for update
				""", (row, index) -> {
			if (!fingerprint.equals(row.getString("fingerprint"))) {
				throw new BookingConflictException(
						"Yêu cầu này đã được gửi với nội dung khác. Vui lòng tải lại trang và thử lại.");
			}
			return row.getObject("addendum_id", UUID.class);
		}, request.actor(), request.key());
	}


	public AddendumView preview(Contract contract, UUID meal, AddendumDrafts.Draft draft) {
		String version = digest(contract.getId() + ":" + meal + ":" + json.writeValueAsString(draft));
		return AddendumView.builder().contractId(contract.getId()).mealId(meal).contentVersion(version)
				.status(AddendumStatus.PENDING).before(draft.before()).after(draft.after())
				.difference(draft.difference()).extraDeposit(draft.extra()).build();
	}


	public AddendumView create(AddendumView preview, Request request, OffsetDateTime now) {
		Integer open = jdbc.queryForObject("""
				select count(*) from addenda where meal_id = ? and status in ('PENDING','AWAITING_EXTRA_DEPOSIT')
				""", Integer.class, request.meal());
		if (open != 0) {
			throw new BookingConflictException("Bữa đã có phụ lục đang chờ.");
		}
		var id = UUID.randomUUID();
		var view = preview.toBuilder().id(id).number("PL-" + id).createdById(request.actor())
				.createdAt(now.withOffsetSameInstant(java.time.ZoneOffset.UTC)).build();
		jdbc.update("""
				insert into addenda(id,contract_id,meal_id,number,type,content_before,content_after,
					difference,extra_deposit,status,created_by_id,created_at)
				values (?,?,?,?, 'MEAL_CHANGE',?,?,?,?,'PENDING',?,?)
				""", id, view.contractId(), view.mealId(), view.number(), json.writeValueAsString(view.before()),
				json.writeValueAsString(view.after()), view.difference(), view.extraDeposit(), request.actor(), now);
		BigDecimal paid = jdbc.queryForObject("""
				select coalesce(sum(case when t.type = 'PAYMENT' then a.amount else -a.amount end),0)
				from payment_allocations a join payment_transactions t on t.id = a.transaction_id
				where a.meal_id = ? and t.status = 'SUCCEEDED'
				""", BigDecimal.class, request.meal());
		jdbc.update("""
				insert into addendum_versions(addendum_id,content_version,reason,funding_floor) values (?,?,?,?)
				""", id, view.contentVersion(), request.input().reason().strip(), paid.add(view.extraDeposit()));
		jdbc.update("update addendum_requests set addendum_id = ? where actor_id = ? and request_key = ?", id,
				request.actor(), request.key());
		return view;
	}


	public AddendumView read(UUID id) {
		return jdbc.query(
				"""
						select a.*,v.content_version,v.application_issue from addenda a join addendum_versions v on v.addendum_id = a.id where a.id = ?
						""",
				(row, index) -> AddendumView.builder().id(id).contractId(row.getObject("contract_id", UUID.class))
						.mealId(row.getObject("meal_id", UUID.class)).number(row.getString("number"))
						.contentVersion(row.getString("content_version"))
						.status(AddendumStatus.valueOf(row.getString("status")))
						.before(json.readValue(row.getString("content_before"), AddendumMealContent.class))
						.after(json.readValue(row.getString("content_after"), AddendumMealContent.class))
						.difference(row.getBigDecimal("difference")).extraDeposit(row.getBigDecimal("extra_deposit"))
						.createdById(row.getObject("created_by_id", UUID.class))
						.createdAt(row.getObject("created_at", OffsetDateTime.class)).confirmation(confirmation(id))
						.applicationIssue(row.getString("application_issue")).build(),
				id).stream().findFirst().orElseThrow(BookingNotFoundException::new);
	}


	public ConfirmationView confirmation(UUID id) {
		return jdbc
				.query("select * from document_confirmations where addendum_id = ?",
						(row, index) -> new ConfirmationView(row.getObject("id", UUID.class),
								ConfirmationMethod.valueOf(row.getString("method")),
								row.getObject("confirmed_by_id", UUID.class), row.getString("signer_name"),
								row.getObject("signed_at", OffsetDateTime.class),
								row.getObject("recorded_by_id", UUID.class),
								row.getObject("signed_attachment_id", UUID.class)),
						id)
				.stream().findFirst().orElse(null);
	}


	public boolean unchanged(AddendumMealContent before, AddendumMealContent current) {
		return normalized(before).equals(normalized(current));
	}


	private static AddendumMealContent normalized(AddendumMealContent value) {
		var price = value.price();
		var normalizedPrice = price.toBuilder().dishAmount(price.dishAmount().stripTrailingZeros())
				.serviceAmount(price.serviceAmount().stripTrailingZeros())
				.deliveryFee(price.deliveryFee().stripTrailingZeros()).surcharge(price.surcharge().stripTrailingZeros())
				.taxRate(price.taxRate().stripTrailingZeros()).taxAmount(price.taxAmount().stripTrailingZeros())
				.roundingDifference(price.roundingDifference().stripTrailingZeros())
				.total(price.total().stripTrailingZeros()).build();
		var dishes = value.dishes().stream().map(dish -> new MealDishView(dish.dishId(), dish.dishNameSnapshot(),
				dish.standardUnitPriceSnapshot().stripTrailingZeros())).toList();
		return new AddendumMealContent(value.servingTables(), dishes, normalizedPrice);
	}


	private static String digest(String value) {
		try {
			return HexFormat.of()
					.formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException failure) {
			throw new IllegalStateException("SHA-256 is unavailable", failure);
		}
	}

	public record Request(UUID actor, UUID key, UUID meal, AddendumInput input) {
	}
}
