package mastercookvn.mastercookvn.catalog.seed;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.ConfigurableEnvironment;

@Configuration(proxyBeanMethods = false)
@Profile("seed-catalog")
public class CatalogSeedConfiguration {
	@Bean
	CatalogSeedLoader catalogSeedLoader() {
		return new CatalogSeedLoader();
	}


	@Bean
	CatalogSeedRunner catalogSeedRunner(CatalogSeedLoader loader, ObjectProvider<CatalogSeedApplier> applier,
			ConfigurableEnvironment environment) {
		var source = environment.getPropertySources().get("catalogSeedInputs");
		if (source == null || !(source.getProperty("validated") instanceof CatalogSeedInputs inputs)) {
			throw new IllegalStateException("Dữ liệu seed-catalog chưa được kiểm tra trước khi khởi động.");
		}
		return new CatalogSeedRunner(loader, applier, environment, inputs);
	}
}
