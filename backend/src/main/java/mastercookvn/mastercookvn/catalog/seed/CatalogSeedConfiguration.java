package mastercookvn.mastercookvn.catalog.seed;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

@Configuration(proxyBeanMethods = false)
@Profile("seed-catalog")
public class CatalogSeedConfiguration {
	@Bean
	CatalogSeedLoader catalogSeedLoader() {
		return new CatalogSeedLoader();
	}


	@Bean
	CatalogSeedRunner catalogSeedRunner(CatalogSeedLoader loader, ObjectProvider<CatalogSeedApplier> applier,
			Environment environment) {
		return new CatalogSeedRunner(loader, applier, environment);
	}
}
