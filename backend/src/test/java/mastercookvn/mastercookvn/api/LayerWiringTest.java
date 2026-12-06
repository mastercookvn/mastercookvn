package mastercookvn.mastercookvn.api;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import mastercookvn.mastercookvn.accounts.AccountController;
import mastercookvn.mastercookvn.attachments.AttachmentController;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.Upload;
import mastercookvn.mastercookvn.application.NotImplementedException;
import mastercookvn.mastercookvn.booking.BookingController;
import mastercookvn.mastercookvn.catalog.CatalogController;
import mastercookvn.mastercookvn.catalog.CatalogService;
import mastercookvn.mastercookvn.contracts.ContractController;
import mastercookvn.mastercookvn.equipment.EquipmentController;
import mastercookvn.mastercookvn.inventory.InventoryController;
import mastercookvn.mastercookvn.payments.PaymentController;
import mastercookvn.mastercookvn.reporting.ReportingController;
import mastercookvn.mastercookvn.settings.SettingsController;
import mastercookvn.mastercookvn.staffing.StaffingController;
import org.junit.jupiter.api.Test;
import org.mockito.invocation.InvocationOnMock;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamSource;
import org.springframework.web.multipart.MultipartFile;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.mock;

class LayerWiringTest {
	private static final List<Class<?>> CONTROLLERS = List.of(AccountController.class, AttachmentController.class,
			BookingController.class, CatalogController.class, ContractController.class, EquipmentController.class,
			InventoryController.class, PaymentController.class, ReportingController.class, SettingsController.class,
			StaffingController.class);

	private static final Set<Class<?>> IMPLEMENTED_SERVICES = Set.of(CatalogService.class);

	@Test
	void everyControllerPassesItsArgumentsToTheMatchingService() throws Exception {
		for (Class<?> type : CONTROLLERS) {
			var constructor = type.getConstructors()[0];
			Class<?> serviceType = constructor.getParameterTypes()[0];
			AtomicReference<InvocationOnMock> called = new AtomicReference<>();
			RuntimeException sentinel = new IllegalStateException("delegation sentinel");
			Object service = mock(serviceType, invocation -> {
				called.set(invocation);
				throw sentinel;
			});
			Object controller = constructor.newInstance(service);
			for (Method method : type.getDeclaredMethods()) {
				Object[] arguments = Arrays.stream(method.getParameterTypes()).map(LayerWiringTest::sample).toArray();
				called.set(null);
				assertThatThrownBy(() -> method.invoke(controller, arguments))
						.as(type.getSimpleName() + "." + method.getName()).isInstanceOf(InvocationTargetException.class)
						.hasCause(sentinel);
				assertThat(called.get()).isNotNull();
				assertThat(called.get().getMethod().getName()).isEqualTo(method.getName());
				if (type == AttachmentController.class && method.getName().equals("upload")) {
					assertThat(called.get().getArguments()).hasSize(3);
					assertThat(called.get().getArgument(0, UUID.class)).isEqualTo(arguments[0]);
					assertThat((Object) called.get().getArgument(1)).isEqualTo(arguments[1]);
					Upload upload = called.get().getArgument(2);
					assertThat(upload.originalName()).isEqualTo("example.png");
					assertThat(upload.contentType()).isEqualTo("image/png");
					assertThat(upload.size()).isEqualTo(3);
					assertThat(upload.content().getInputStream().readAllBytes()).containsExactly(1, 2, 3);
				} else {
					assertThat(called.get().getArguments()).containsExactly(arguments);
				}
			}
		}
	}


	@Test
	void everyControllerReturnsTheServiceResultUnchanged() throws Exception {
		for (Class<?> type : CONTROLLERS) {
			var constructor = type.getConstructors()[0];
			Class<?> serviceType = constructor.getParameterTypes()[0];
			AtomicReference<Object> result = new AtomicReference<>();
			Object service = mock(serviceType, invocation -> result.get());
			Object controller = constructor.newInstance(service);
			for (Method method : type.getDeclaredMethods()) {
				if (method.getReturnType() == void.class) {
					continue;
				}
				Object expected = sample(method.getReturnType());
				result.set(expected);
				Object[] arguments = Arrays.stream(method.getParameterTypes()).map(LayerWiringTest::sample).toArray();
				assertThat(method.invoke(controller, arguments)).as(type.getSimpleName() + "." + method.getName())
						.isSameAs(expected);
			}
		}
	}


	@Test
	void everyServiceOperationFailsExplicitlyUntilImplemented() throws Exception {
		for (Class<?> type : CONTROLLERS) {
			Class<?> serviceType = type.getConstructors()[0].getParameterTypes()[0];
			if (IMPLEMENTED_SERVICES.contains(serviceType)) {
				continue;
			}
			Object service = serviceType.getConstructor().newInstance();
			for (Method method : serviceType.getDeclaredMethods()) {
				Object[] arguments = Arrays.stream(method.getParameterTypes()).map(LayerWiringTest::sample).toArray();
				assertThatThrownBy(() -> method.invoke(service, arguments))
						.as(serviceType.getSimpleName() + "." + method.getName())
						.isInstanceOf(InvocationTargetException.class)
						.hasCauseInstanceOf(NotImplementedException.class);
			}
		}
	}


	private static Object sample(Class<?> type) {
		if (type == String.class)
			return "sample";
		if (type == UUID.class)
			return UUID.randomUUID();
		if (type == LocalDate.class)
			return LocalDate.of(2026, 11, 20);
		if (type == YearMonth.class)
			return YearMonth.of(2026, 11);
		if (type == OffsetDateTime.class)
			return OffsetDateTime.parse("2026-11-20T11:00:00+07:00");
		if (type == Boolean.class || type == boolean.class)
			return true;
		if (type == Integer.class || type == int.class)
			return 1;
		if (type == Long.class || type == long.class)
			return 1L;
		if (type == BigDecimal.class)
			return BigDecimal.ONE;
		if (type == List.class)
			return List.of();
		if (type == Set.class)
			return Set.of();
		if (type == Map.class)
			return Map.of();
		if (type == InputStreamSource.class)
			return new ByteArrayResource(new byte[]{1, 2, 3});
		if (type.isEnum())
			return type.getEnumConstants()[0];
		if (type == MultipartFile.class) {
			return new MockMultipartFile("file", "example.png", "image/png", new byte[]{1, 2, 3});
		}
		if (type.isRecord()) {
			try {
				var components = type.getRecordComponents();
				Class<?>[] types = Arrays.stream(components).map(component -> component.getType())
						.toArray(Class<?>[]::new);
				Object[] values = Arrays.stream(types).map(LayerWiringTest::sample).toArray();
				return type.getDeclaredConstructor(types).newInstance(values);
			} catch (ReflectiveOperationException exception) {
				throw new AssertionError("Cannot construct " + type.getName(), exception);
			}
		}
		throw new AssertionError("Add an explicit sample for " + type.getName());
	}
}
