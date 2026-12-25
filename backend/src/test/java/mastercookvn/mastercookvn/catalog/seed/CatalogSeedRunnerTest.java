package mastercookvn.mastercookvn.catalog.seed;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.mock.env.MockEnvironment;

@ExtendWith(OutputCaptureExtension.class)
class CatalogSeedRunnerTest {
	@Test
	void validationErrorsAreReportedWithoutResolvingWriter(CapturedOutput output) {
		var loader = mock(CatalogSeedLoader.class);
		ObjectProvider<CatalogSeedApplier> provider = mock(ObjectProvider.class);
		var failure = new InvalidCatalogSeedException(java.util.List.of("manifest.json [$] checksum mismatch"));
		when(loader.load()).thenThrow(failure);
		assertThatThrownBy(() -> new CatalogSeedRunner(loader, provider, new MockEnvironment())
				.run(new DefaultApplicationArguments())).isSameAs(failure);
		assertThat(output).contains("VALIDATION_FAILED", "manifest.json [$] checksum mismatch");
		verifyNoInteractions(provider);
	}


	@Test
	void dryRunLoadsOnceWithoutResolvingWriter() {
		var loader = mock(CatalogSeedLoader.class);
		var seed = new CatalogSeedLoader().load();
		when(loader.load()).thenReturn(seed);
		var operations = new CatalogSeedLoader().loadOperations();
		when(loader.loadOperations()).thenReturn(operations);
		var foodCost = new CatalogSeedLoader().loadFoodCost(seed);
		when(loader.loadFoodCost(seed)).thenReturn(foodCost);
		var showcase = new CatalogSeedLoader().loadShowcase(seed, operations);
		when(loader.loadShowcase(seed, operations)).thenReturn(showcase);
		ObjectProvider<CatalogSeedApplier> provider = mock(ObjectProvider.class);
		new CatalogSeedRunner(loader, provider, new MockEnvironment()).run(new DefaultApplicationArguments());
		verify(loader).load();
		verify(loader).loadOperations();
		verify(loader).loadFoodCost(seed);
		verify(loader).loadShowcase(seed, operations);
		verifyNoInteractions(provider);
	}


	@Test
	void usesPrevalidatedSnapshotWithoutReloading() {
		var loader = mock(CatalogSeedLoader.class);
		var packaged = new CatalogSeedLoader();
		var catalog = packaged.load();
		var operations = packaged.loadOperations();
		var inputs = new CatalogSeedInputs(catalog, operations, packaged.loadFoodCost(catalog),
				packaged.loadShowcase(catalog, operations));
		ObjectProvider<CatalogSeedApplier> provider = mock(ObjectProvider.class);
		new CatalogSeedRunner(loader, provider, new MockEnvironment(), inputs).run(new DefaultApplicationArguments());
		verifyNoInteractions(loader, provider);
	}


	@Test
	void applyCallsWriterOnce(CapturedOutput output) {
		var loader = mock(CatalogSeedLoader.class);
		var seed = new CatalogSeedLoader().load();
		when(loader.load()).thenReturn(seed);
		var operations = new CatalogSeedLoader().loadOperations();
		when(loader.loadOperations()).thenReturn(operations);
		var foodCost = new CatalogSeedLoader().loadFoodCost(seed);
		when(loader.loadFoodCost(seed)).thenReturn(foodCost);
		var showcase = new CatalogSeedLoader().loadShowcase(seed, operations);
		when(loader.loadShowcase(seed, operations)).thenReturn(showcase);
		ObjectProvider<CatalogSeedApplier> provider = mock(ObjectProvider.class);
		var applier = mock(CatalogSeedApplier.class);
		when(provider.getObject()).thenReturn(applier);
		when(applier.apply(seed, operations, foodCost, CatalogSeedSelection.all()))
				.thenReturn(new CatalogSeedApplier.ApplyResult(CatalogSeedResult.Status.APPLIED,
						CatalogSeedResult.Status.APPLIED, CatalogSeedResult.Status.APPLIED));
		when(applier.applyShowcase(showcase)).thenReturn(CatalogSeedResult.Status.APPLIED);
		new CatalogSeedRunner(loader, provider,
				new MockEnvironment().withProperty("app.seed.catalog.apply", "true").withProperty(
						"spring.datasource.url",
						"jdbc:postgresql://user:password-secret@localhost/demo?token=query-secret"))
				.run(new DefaultApplicationArguments());
		verify(loader).load();
		verify(applier).apply(seed, operations, foodCost, CatalogSeedSelection.all());
		verify(applier).applyShowcase(showcase);
		assertThat(output).contains("mode=apply", "APPLIED", "target=[đã ẩn]").doesNotContain("password-secret",
				"query-secret", "user:");
	}


	@Test
	void selectingShowcaseOnlySkipsBaseDatasets(CapturedOutput output) {
		var loader = mock(CatalogSeedLoader.class);
		var seed = new CatalogSeedLoader().load();
		when(loader.load()).thenReturn(seed);
		var operations = new CatalogSeedLoader().loadOperations();
		when(loader.loadOperations()).thenReturn(operations);
		var foodCost = new CatalogSeedLoader().loadFoodCost(seed);
		when(loader.loadFoodCost(seed)).thenReturn(foodCost);
		var showcase = new CatalogSeedLoader().loadShowcase(seed, operations);
		when(loader.loadShowcase(seed, operations)).thenReturn(showcase);
		ObjectProvider<CatalogSeedApplier> provider = mock(ObjectProvider.class);
		var applier = mock(CatalogSeedApplier.class);
		when(provider.getObject()).thenReturn(applier);
		when(applier.applyShowcase(showcase)).thenReturn(CatalogSeedResult.Status.APPLIED);
		new CatalogSeedRunner(loader, provider,
				new MockEnvironment().withProperty("app.seed.catalog.apply", "true")
						.withProperty(CatalogSeedSelection.PROPERTY, "showcase")
						.withProperty("spring.datasource.url", "jdbc:postgresql://localhost:5432/mastercookvn"))
				.run(new DefaultApplicationArguments());
		verify(applier, never()).apply(any(), any(), any(), any());
		verify(applier).applyShowcase(showcase);
		assertThat(output).contains("catalog=SKIPPED operations=SKIPPED foodCost=SKIPPED", "showcase=APPLIED");
	}


	@Test
	void selectingBaseOnlySkipsShowcase(CapturedOutput output) {
		var loader = mock(CatalogSeedLoader.class);
		var seed = new CatalogSeedLoader().load();
		when(loader.load()).thenReturn(seed);
		var operations = new CatalogSeedLoader().loadOperations();
		when(loader.loadOperations()).thenReturn(operations);
		var foodCost = new CatalogSeedLoader().loadFoodCost(seed);
		when(loader.loadFoodCost(seed)).thenReturn(foodCost);
		var showcase = new CatalogSeedLoader().loadShowcase(seed, operations);
		when(loader.loadShowcase(seed, operations)).thenReturn(showcase);
		ObjectProvider<CatalogSeedApplier> provider = mock(ObjectProvider.class);
		var applier = mock(CatalogSeedApplier.class);
		when(provider.getObject()).thenReturn(applier);
		var selection = CatalogSeedSelection.parse("operations");
		when(applier.apply(seed, operations, foodCost, selection)).thenReturn(new CatalogSeedApplier.ApplyResult(
				CatalogSeedResult.Status.SKIPPED, CatalogSeedResult.Status.APPLIED, CatalogSeedResult.Status.SKIPPED));
		new CatalogSeedRunner(loader, provider,
				new MockEnvironment().withProperty("app.seed.catalog.apply", "true")
						.withProperty(CatalogSeedSelection.PROPERTY, "operations"))
				.run(new DefaultApplicationArguments());
		verify(applier).apply(seed, operations, foodCost, selection);
		verify(applier, never()).applyShowcase(any());
		assertThat(output).contains("catalog=SKIPPED operations=APPLIED foodCost=SKIPPED", "showcase=SKIPPED");
	}


	@Test
	void loaderFailureNeverResolvesWriterAndArgumentsNeverLoad() {
		var loader = mock(CatalogSeedLoader.class);
		ObjectProvider<CatalogSeedApplier> provider = mock(ObjectProvider.class);
		when(loader.load()).thenThrow(new IllegalStateException("invalid dataset"));
		var runner = new CatalogSeedRunner(loader, provider, new MockEnvironment());
		assertThatThrownBy(() -> runner.run(new DefaultApplicationArguments()))
				.isInstanceOf(IllegalStateException.class);
		verifyNoInteractions(provider);
		clearInvocations(loader);
		assertThatThrownBy(() -> runner.run(new DefaultApplicationArguments("--apply")))
				.isInstanceOf(IllegalStateException.class);
		verifyNoInteractions(loader, provider);
	}


	@ParameterizedTest
	@ValueSource(strings = {"jdbc:postgresql://user:password-secret@localhost:5433/demo?token=query-secret",
			"jdbc:postgresql://[::1]:5433/demo?password=query-secret", "malformed-password-secret",
			"jdbc:postgresql://localhost:5433/demo/password-secret",
			"jdbc:postgresql://localhost/demo%0apassword-secret"})
	void targetNeverIncludesCredentialsQueriesOrMalformedInput(String url) {
		assertThat(CatalogSeedRunner.safeTarget(url)).doesNotContain("password-secret", "query-secret", "user:", "?");
	}


	@Test
	void targetSupportsHostPortDatabaseAndIpv6() {
		assertThat(CatalogSeedRunner.safeTarget("jdbc:postgresql://localhost:5433/demo?password=secret"))
				.isEqualTo("localhost:5433/demo");
		assertThat(CatalogSeedRunner.safeTarget("jdbc:postgresql://[::1]:5433/demo")).isEqualTo("[::1]:5433/demo");
	}
}
