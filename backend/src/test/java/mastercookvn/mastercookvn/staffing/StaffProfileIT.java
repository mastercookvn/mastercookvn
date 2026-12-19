package mastercookvn.mastercookvn.staffing;

import static mastercookvn.mastercookvn.api.ApiTypes.*;
import static mastercookvn.mastercookvn.staffing.StaffingDtos.*;
import static org.assertj.core.api.Assertions.*;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("integration-test")
@Transactional
class StaffProfileIT {
	@Autowired
	private StaffingService service;

	@Autowired
	private JdbcTemplate jdbc;

	@Autowired
	private EntityManager entities;

	@BeforeEach
	void prepare() {
		authenticate("HR_MANAGER");
	}


	@AfterEach
	void clearActor() {
		SecurityContextHolder.clearContext();
	}


	@Test
	void createDoesNotCreateAccount() {
		long accounts = count("accounts");
		var saved = service.createStaff(input("  Nguyễn   An  ", "+84 909 400 001", true));
		entities.flush();
		entities.clear();
		assertThat(saved.id()).isNotNull();
		assertThat(saved.name()).isEqualTo("Nguyễn An");
		assertThat(saved.phone()).isEqualTo("0909400001");
		assertThat(service.staffDetail(saved.id())).isEqualTo(saved);
		assertThat(count("accounts")).isEqualTo(accounts);
	}


	@Test
	void positionDoesNotGrantRole() {
		long roles = count("account_roles");
		var profile = service.createStaff(input("Người kiểm đếm", "0909400002", true));
		assertThat(profile.position()).isEqualTo(StaffPosition.COUNTER);
		authenticate("STOREKEEPER");
		assertThatThrownBy(() -> service.staffDetail(profile.id())).isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(() -> service.createStaff(input("Bị từ chối", "0909400003", true)))
				.isInstanceOf(AccessDeniedException.class);
		assertThat(count("account_roles")).isEqualTo(roles);
		assertThat(jdbc.queryForObject("select count(*) from staff where phone = '0909400003'", Long.class)).isZero();
	}


	@Test
	void inactiveProfileExcludedFromNewCapacity() {
		var saved = service.createStaff(input("B2 ngừng làm", "0909400004", true));
		service.updateStaff(saved.id(), input("B2 ngừng làm", saved.phone(), false));
		var active = service.staff(new StaffFilter("B2 ngừng làm", null, null, true), page());
		var inactive = service.staff(new StaffFilter("B2 ngừng làm", null, null, false), page());
		assertThat(active.items()).isEmpty();
		assertThat(inactive.items()).extracting(StaffView::id).containsExactly(saved.id());
		assertThat(service.staffDetail(saved.id()).active()).isFalse();
	}


	@Test
	void updateRetainsAssignmentHistory() {
		var saved = service.createStaff(input("B2 nhân sự lịch sử", "0909400005", true));
		UUID customer = UUID.randomUUID();
		UUID account = UUID.randomUUID();
		UUID order = UUID.randomUUID();
		UUID meal = UUID.randomUUID();
		UUID assignment = UUID.randomUUID();
		var starts = OffsetDateTime.parse("2026-12-25T15:00:00+07:00");
		jdbc.update("insert into customers (id, name, phone) values (?, 'Khách B2', '0909400005')", customer);
		jdbc.update("""
				insert into accounts (id, phone, password_hash, display_name, status, staff_id)
				values (?, '0909400005', 'unused', 'Tài khoản B2', 'ACTIVE', ?)
				""", account, saved.id());
		jdbc.update("""
				insert into orders (id, code, customer_id, created_by_id, channel, status, created_at)
				values (?, ?, ?, ?, 'ONLINE', 'ACCEPTED', ?)
				""", order, order.toString(), customer, account, starts.minusDays(5));
		jdbc.update("""
				insert into meals (id, order_id, event_type, address, starts_at, ends_at,
				original_serving_tables, serving_tables, setup_tables, setup_chairs, status)
				values (?, ?, 'Gia đình', 'TP HCM', ?, ?, 10, 10, 10, 100, 'CONFIRMED')
				""", meal, order, starts.plusHours(3), starts.plusHours(6));
		jdbc.update("""
				insert into staff_assignments (id, meal_id, staff_id, position, task, starts_at,
				ends_at, status, assigned_by_id) values (?, ?, ?, 'COUNTER', 'Kiểm đếm', ?, ?, 'ACTIVE', ?)
				""", assignment, meal, saved.id(), starts, starts.plusHours(6), account);
		long families = count("refresh_sessions");
		var changed = service.updateStaff(saved.id(),
				new StaffInput("Tên mới", "0909400006", StaffType.PERMANENT, StaffPosition.COOK, false));
		entities.flush();
		entities.clear();
		assertThat(changed.active()).isFalse();
		assertThat(
				jdbc.queryForMap("select staff_id, position, status from staff_assignments where id = ?", assignment))
				.containsEntry("staff_id", saved.id()).containsEntry("position", "COUNTER")
				.containsEntry("status", "ACTIVE");
		assertThat(jdbc.queryForObject("select phone from accounts where id = ?", String.class, account))
				.isEqualTo("0909400005");
		assertThat(jdbc.queryForObject("select phone from customers where id = ?", String.class, customer))
				.isEqualTo("0909400005");
		assertThat(count("refresh_sessions")).isEqualTo(families);
		assertThat(service.staffDetail(saved.id()).position()).isEqualTo(StaffPosition.COOK);
	}


	@Test
	void staffQueriesApplyRoleAndPagination() {
		service.createStaff(input("B2 tìm kiếm A", "0909400007", true));
		var second = service.createStaff(input("B2 tìm kiếm B", "0909400008", true));
		service.createStaff(
				new StaffInput("B2 tìm kiếm C", "0909400009", StaffType.PERMANENT, StaffPosition.COOK, true));
		var filter = new StaffFilter("B2 tìm kiếm", StaffPosition.COUNTER, StaffType.TEMPORARY, true);
		var result = service.staff(filter, new PageQuery(1, 1, "name,asc"));
		assertThat(result.totalElements()).isEqualTo(2);
		assertThat(result.items()).extracting(StaffView::id).containsExactly(second.id());
		assertThat(result.hasNext()).isFalse();
		assertThat(service.staff(new StaffFilter("B2 tìm%", null, null, null), page()).items()).isEmpty();
		assertThatThrownBy(() -> service.staff(filter, new PageQuery(0, 20, "phone")))
				.isInstanceOf(mastercookvn.mastercookvn.application.InvalidSortException.class);
		authenticate("BRANCH_MANAGER");
		assertThat(service.staffDetail(second.id()).id()).isEqualTo(second.id());
		authenticate("CONSULTANT");
		assertThatThrownBy(() -> service.staff(filter, page())).isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(() -> service.updateStaff(second.id(), input("Từ chối", "0909400010", true)))
				.isInstanceOf(AccessDeniedException.class);
	}


	@Test
	void invalidAndDuplicatePhonesAreRejected() {
		assertThatThrownBy(() -> service.createStaff(input("B2 sai", "not-a-phone", true)))
				.isInstanceOf(mastercookvn.mastercookvn.accounts.InvalidPhoneException.class);
		service.createStaff(input("B2 trùng", "0909400011", true));
		assertThatThrownBy(() -> service.createStaff(input("B2 trùng", "+84 909 400 011", true)))
				.isInstanceOf(mastercookvn.mastercookvn.application.ApplicationException.class);
	}


	private long count(String table) {
		return jdbc.queryForObject("select count(*) from " + table, Long.class);
	}


	private static StaffInput input(String name, String phone, boolean active) {
		return new StaffInput(name, phone, StaffType.TEMPORARY, StaffPosition.COUNTER, active);
	}


	private static PageQuery page() {
		return new PageQuery(0, 20, null);
	}


	private static void authenticate(String role) {
		SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("staff-test",
				"unused", List.of(new SimpleGrantedAuthority("ROLE_" + role))));
	}
}
