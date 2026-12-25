package mastercookvn.mastercookvn.catalog.seed;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.Builder;
import mastercookvn.mastercookvn.catalog.seed.CatalogSeedLoader.Cursor;
import mastercookvn.mastercookvn.persistence.DomainTypes.EquipmentBasis;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffPosition;
import mastercookvn.mastercookvn.persistence.DomainTypes.StaffType;
import mastercookvn.mastercookvn.staffing.Staff;

public final class OperationsSeed {
	private final String version;

	private final String checksum;

	private final List<Equipment> equipment;

	private final List<Person> staff;

	private final List<Service> services;

	private OperationsSeed(String version, String checksum, List<Equipment> equipment, List<Person> staff,
			List<Service> services) {
		this.version = version;
		this.checksum = checksum;
		this.equipment = List.copyOf(equipment);
		this.staff = List.copyOf(staff);
		this.services = List.copyOf(services);
	}


	public String version() {
		return version;
	}


	public String checksum() {
		return checksum;
	}


	public List<Equipment> equipment() {
		return equipment;
	}


	public List<Person> staff() {
		return staff;
	}


	public List<Service> services() {
		return services;
	}

	@Builder
	public record Equipment(UUID id, String name, String unit, EquipmentBasis basis, BigDecimal rate,
			BigDecimal reserve, int minimum, BigDecimal compensation, int owned, int ready, int inUse, int damaged,
			boolean active) {
	}

	@Builder
	public record Person(UUID id, String name, String phone, StaffType type, StaffPosition position, String status) {
	}

	@Builder
	public record Service(UUID id, String name, String description, String unit, BigDecimal unitPrice, boolean active) {
	}

	static OperationsSeed load(CatalogSeedLoader loader) {
		byte[] bytes = loader.bytes("operations.json");
		Cursor root = CatalogSeedLoader.parse("operations.json", bytes);
		root.fields("version", "equipment", "staff", "services");
		return read(root, "operations-v1", CatalogSeedLoader.sha256(bytes));
	}


	static OperationsSeed read(Cursor root, String expectedVersion, String checksum) {
		var seed = new OperationsSeed(root.text("version"), checksum, root.list("equipment", OperationsSeed::equipment),
				root.list("staff", OperationsSeed::person), root.list("services", OperationsSeed::service));
		seed.validate(root.resource(), expectedVersion);
		return seed;
	}


	private static Equipment equipment(Cursor value) {
		value.fields("id", "name", "unit", "basis", "rate", "reserve", "minimum", "compensation", "owned", "ready",
				"inUse", "damaged", "active");
		return Equipment.builder().id(uuid(value.child("id"))).name(value.text("name")).unit(value.text("unit"))
				.basis(enumeration(value.child("basis"), EquipmentBasis.class))
				.rate(value.child("rate").node().isNull() ? null : value.decimal("rate"))
				.reserve(value.decimal("reserve")).minimum(value.integer("minimum"))
				.compensation(value.decimal("compensation")).owned(value.integer("owned")).ready(value.integer("ready"))
				.inUse(value.integer("inUse")).damaged(value.integer("damaged")).active(value.bool("active")).build();
	}


	private static Person person(Cursor value) {
		value.fields("id", "name", "phone", "type", "position", "status");
		return Person.builder().id(uuid(value.child("id"))).name(value.text("name")).phone(value.text("phone"))
				.type(enumeration(value.child("type"), StaffType.class))
				.position(enumeration(value.child("position"), StaffPosition.class)).status(value.text("status"))
				.build();
	}


	private static Service service(Cursor value) {
		value.fields("id", "name", "description", "unit", "unitPrice", "active");
		return Service.builder().id(uuid(value.child("id"))).name(value.text("name"))
				.description(value.text("description")).unit(value.text("unit")).unitPrice(value.decimal("unitPrice"))
				.active(value.bool("active")).build();
	}


	static UUID uuid(Cursor value) {
		try {
			String text = value.text();
			UUID id = UUID.fromString(text);
			if (!id.toString().equals(text)) {
				throw value.invalid("expected canonical UUID");
			}
			return id;
		} catch (IllegalArgumentException exception) {
			throw value.invalid("expected canonical UUID");
		}
	}


	private static <E extends Enum<E>> E enumeration(Cursor value, Class<E> type) {
		try {
			return Enum.valueOf(type, value.text());
		} catch (IllegalArgumentException exception) {
			throw value.invalid("unknown enum value");
		}
	}


	private void validate(String resource, String expectedVersion) {
		require(resource, expectedVersion.equals(version), "version");
		require(resource, !equipment.isEmpty() && !staff.isEmpty() && !services.isEmpty(), "collections");
		Set<UUID> ids = new HashSet<>();
		Set<String> names = new HashSet<>();
		for (Equipment item : equipment) {
			require(resource, ids.add(item.id()) && unique(names, item.name()) && nonblank(item.unit()),
					"equipment identity");
			require(resource, item.active() && item.minimum() >= 0 && item.owned() >= 0 && item.ready() == item.owned()
					&& item.inUse() == 0 && item.damaged() == 0, "equipment stock");
			require(resource, number(item.compensation(), 24, 0) && number(item.reserve(), 18, 8)
					&& (item.rate() == null ? item.basis() == EquipmentBasis.MANUAL : number(item.rate(), 24, 6)),
					"equipment values");
		}
		names.clear();
		Set<String> phones = new HashSet<>(
				List.of("0909909909", "0900000001", "0900000002", "0900000003", "0900000004", "0900000005"));
		for (Person person : staff) {
			require(resource,
					ids.add(person.id()) && unique(names, person.name()) && person.phone().matches("0[0-9]{9}")
							&& phones.add(person.phone()) && Staff.ACTIVE_STATUS.equals(person.status()),
					"staff identity");
		}
		names.clear();
		for (Service service : services) {
			require(resource, ids.add(service.id()) && unique(names, service.name()) && nonblank(service.unit())
					&& nonblank(service.description()) && service.active() && number(service.unitPrice(), 24, 0),
					"service values");
		}
	}


	private static boolean unique(Set<String> names, String name) {
		return nonblank(name) && names.add(CatalogSeedValidator.canonical(name));
	}


	private static boolean nonblank(String text) {
		return text != null && !text.isBlank() && text.indexOf('\0') < 0 && text.length() <= 255;
	}


	private static boolean number(BigDecimal value, int precision, int scale) {
		if (value == null || value.signum() < 0) {
			return false;
		}
		BigDecimal stripped = value.stripTrailingZeros();
		return stripped.scale() <= scale && (long) stripped.precision() - stripped.scale() <= precision - scale;
	}


	private static void require(String resource, boolean condition, String field) {
		if (!condition) {
			throw new InvalidCatalogSeedException(List.of(resource + " [$] " + field + ": invalid or duplicate"));
		}
	}
}
