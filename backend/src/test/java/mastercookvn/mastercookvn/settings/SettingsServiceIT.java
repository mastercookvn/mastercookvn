package mastercookvn.mastercookvn.settings;

import static mastercookvn.mastercookvn.settings.SettingsDtos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import mastercookvn.mastercookvn.accounts.CurrentAccount;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
@Import(SettingsServiceIT.ActorConfiguration.class)
class SettingsServiceIT {
	private static final UUID ACTOR = UUID.fromString("d1a1ff43-b36d-4f19-ae24-62e86f635798");

	@Autowired
	private SettingsService service;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entities;

	@Autowired
	private JsonMapper mapper;

	@Autowired
	private PricingSettings pricing;

	@BeforeEach
	void prepare() {
		jdbc.update("delete from deposit_refund_tiers");
		jdbc.update("delete from business_settings");
		jdbc.update("""
				insert into accounts (id, phone, password_hash, display_name, status, failed_login_attempts)
				values (?, '0900900401', 'unused', 'Quản lý tham số', 'ACTIVE', 0)
				""", ACTOR);
		authenticate("BRANCH_MANAGER");
	}


	@AfterEach
	void clearActor() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void defaultsExposeAllParameters() {
		var values = service.settings().values();
		assertThat(values).isEqualTo(input());
		assertThat(service.settings().effectiveAt()).isNull();
		assertThat(service.settings().updatedById()).isNull();
		var publicPolicy = service.policy();
		assertThat(publicPolicy.standardSeatsPerTable()).isEqualTo(10);
		assertThat(publicPolicy.holidaySurchargeRate()).isEqualByComparingTo("0.10");
		assertThat(publicPolicy.tetSurchargeRate()).isEqualByComparingTo("0.20");
		assertThat(publicPolicy.referenceRadiusKm()).isEqualByComparingTo("20");
	}


	@Test
	void managerUpdateRecordsActorAndEffectiveTime() {
		OffsetDateTime before = OffsetDateTime.now().minusSeconds(1);
		var saved = service.update(changed("referenceRadiusKm", 1));
		entities.flush();
		entities.clear();
		assertThat(saved.updatedById()).isEqualTo(ACTOR);
		assertThat(saved.effectiveAt()).isAfterOrEqualTo(before);
		assertThat(service.settings().values().referenceRadiusKm()).isEqualByComparingTo("1");
		assertThat(service.settings().values()).usingRecursiveComparison()
				.withComparatorForType(BigDecimal::compareTo, BigDecimal.class)
				.isEqualTo(changed("referenceRadiusKm", 1));
		assertThat(jdbc.queryForObject("select count(*) from business_settings", Integer.class)).isEqualTo(1);
		service.update(changed("holidaySurchargeRate", "0.15"));
		entities.flush();
		assertThat(jdbc.queryForObject("select count(*) from business_settings", Integer.class)).isEqualTo(2);
		assertThat(service.policy().holidaySurchargeRate()).isEqualByComparingTo("0.15");
		service.update(changed("targetFoodCost", "0.42"));
		assertThat(pricing.current().targetFoodCost()).isEqualByComparingTo("0.42");
	}


	@Test
	void staffReadTheEffectiveOperationalValues() {
		service.update(input().toBuilder().staffArrivalBeforeHours(5).maximumWorkingHoursPerDay(10)
				.minimumRestHoursBetweenShifts(9).setupTablesPerServer(4)
				.compensationExemptLossRate(new BigDecimal("0.03")).build());
		authenticate("HR_MANAGER");
		assertThat(service.operationalPolicy().staffArrivalBeforeHours()).isEqualTo(5);
		assertThat(service.operationalPolicy().maximumWorkingHoursPerDay()).isEqualTo(10);
		assertThat(service.operationalPolicy().minimumRestHoursBetweenShifts()).isEqualTo(9);
		assertThat(service.operationalPolicy().setupTablesPerServer()).isEqualTo(4);
		authenticate("STOREKEEPER");
		assertThat(service.operationalPolicy().compensationExemptLossRate()).isEqualByComparingTo("0.03");
	}


	@Test
	void nonManagerCannotUpdate() {
		authenticate("CONSULTANT");
		assertThatThrownBy(() -> service.update(input())).isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(service::settings).isInstanceOf(AccessDeniedException.class);
		assertThat(service.policy().standardSeatsPerTable()).isEqualTo(10);
		assertThat(jdbc.queryForObject("select count(*) from business_settings", Integer.class)).isZero();
	}


	@Test
	void invalidRangesRollbackWholeUpdate() {
		var invalid = List.of(changed("targetFoodCost", 0), changed("minimumDepositRate", "0.4"),
				changed("minimumDepositRate", "1.1"), changed("maximumDepositRate", "0.4"),
				changed("minimumAdvanceBookingDays", 91), changed("holidaySurchargeRate", "-0.01"),
				changed("depositRefundTiers", List.of(new RefundTier(30, BigDecimal.ONE))),
				changed("depositRefundTiers",
						List.of(new RefundTier(0, BigDecimal.ZERO), new RefundTier(0, BigDecimal.ONE))),
				changed("depositRefundTiers", List.of(new RefundTier(0, BigDecimal.ONE),
						new RefundTier(15, BigDecimal.ZERO), new RefundTier(30, BigDecimal.ONE))));
		for (var values : invalid) {
			assertThatThrownBy(() -> service.update(values)).isInstanceOf(IllegalArgumentException.class);
		}
		assertThat(jdbc.queryForObject("select count(*) from business_settings", Integer.class)).isZero();
	}


	@Test
	void oldContractSnapshotSurvivesSettingsChange() {
		var customer = UUID.randomUUID();
		var order = UUID.randomUUID();
		var contract = UUID.randomUUID();
		jdbc.update("insert into customers (id, name, phone) values (?, 'Khách tham số', '0900900402')", customer);
		jdbc.update("""
				insert into orders (id, code, customer_id, created_by_id, channel, status, created_at)
				values (?, ?, ?, ?, 'ONLINE', 'PENDING', now())
				""", order, "SET-" + order, customer, ACTOR);
		String snapshot = "{\"holidaySurchargeRate\":0.10,\"total\":11000000}";
		jdbc.update(
				"""
						insert into contracts (id, number, order_id, content_snapshot, total_value, status, issued_at, deposit_deadline)
						values (?, ?, ?, ?, 11000000, 'ACTIVE', now(), now() + interval '1 day')
						""",
				contract, "SET-" + contract, order, snapshot);
		service.update(changed("holidaySurchargeRate", "0.30"));
		entities.flush();
		assertThat(jdbc.queryForObject("select content_snapshot from contracts where id = ?", String.class, contract))
				.isEqualTo(snapshot);
		assertThat(jdbc.queryForObject("select total_value from contracts where id = ?", BigDecimal.class, contract))
				.isEqualByComparingTo("11000000");
	}


	@Test
	void legacySettingsReceiveHolidayDefaults() {
		service.update(input());
		entities.flush();
		var columns = jdbc.queryForList("""
				select column_name from information_schema.columns
				where table_schema = current_schema() and table_name = 'business_settings'
				and column_name not in ('id', 'revision', 'holiday_surcharge_rate', 'tet_surcharge_rate')
				order by ordinal_position
				""", String.class);
		String names = String.join(", ", columns);
		var legacy = UUID.randomUUID();
		jdbc.update("insert into business_settings (id, " + names + ") select ?, " + names
				+ " from business_settings limit 1", legacy);
		assertThat(jdbc.queryForObject("select holiday_surcharge_rate from business_settings where id = ?",
				BigDecimal.class, legacy)).isEqualByComparingTo("0.10");
		assertThat(jdbc.queryForObject("select tet_surcharge_rate from business_settings where id = ?",
				BigDecimal.class, legacy)).isEqualByComparingTo("0.20");
	}


	private BusinessSettingsInput changed(String name, Object value) {
		var tree = mapper.valueToTree(input());
		var object = (tools.jackson.databind.node.ObjectNode) tree;
		object.set(name, mapper.valueToTree(value));
		return mapper.treeToValue(object, BusinessSettingsInput.class);
	}


	private static BusinessSettingsInput input() {
		return new BusinessSettingsInput(new BigDecimal("0.35"), BigDecimal.ZERO, 6, new BigDecimal("0.5"),
				BigDecimal.ONE, new BigDecimal("0.1"), 7, 24, 15, 3, 90, 1, 5, 3, new BigDecimal("0.15"),
				List.of(new RefundTier(30, BigDecimal.ONE), new RefundTier(15, new BigDecimal("0.5")),
						new RefundTier(0, BigDecimal.ZERO)),
				BigDecimal.TEN, new BigDecimal("15000"), new BigDecimal("20"), 3, 12, 12, 8, 3, 5, 2, 2,
				new BigDecimal("0.01"), new BigDecimal("500"), 5, new BigDecimal("0.10"), new BigDecimal("0.20"));
	}


	private static void authenticate(String role) {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(ACTOR, null,
				List.of(new SimpleGrantedAuthority("ROLE_" + role))));
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class ActorConfiguration {
		@Bean
		CurrentAccount testSettingsAccount() {
			return new CurrentAccount() {
				public Optional<UUID> accountId() {
					return Optional.of(ACTOR);
				}


				public UUID requireAccountId() {
					return ACTOR;
				}
			};
		}
	}
}
