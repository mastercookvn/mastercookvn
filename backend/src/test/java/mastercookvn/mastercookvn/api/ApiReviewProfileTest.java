package mastercookvn.mastercookvn.api;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.ClassPathBeanDefinitionScanner;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.core.type.filter.AssignableTypeFilter;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import static org.assertj.core.api.Assertions.assertThat;

class ApiReviewProfileTest {
	@ParameterizedTest
	@ValueSource(strings = {"api", "api-review", "bootstrap-admin", "production"})
	void seedRunnerIsAbsentOutsideSeedProfile(String profile) {
		try (var context = new AnnotationConfigApplicationContext()) {
			context.getEnvironment().setActiveProfiles(profile);
			context.register(mastercookvn.mastercookvn.catalog.seed.CatalogSeedConfiguration.class);
			context.refresh();
			assertThat(context.getBeansOfType(mastercookvn.mastercookvn.catalog.seed.CatalogSeedRunner.class))
					.isEmpty();
			assertThat(context.getBeansOfType(mastercookvn.mastercookvn.catalog.seed.CatalogSeedLoader.class))
					.isEmpty();
		}
	}


	@ParameterizedTest
	@ValueSource(strings = {"", "production"})
	void reviewSurfaceIsAbsentOutsideReviewProfile(String profile) {
		try (var context = new AnnotationConfigApplicationContext()) {
			if (!profile.isEmpty()) {
				context.getEnvironment().setActiveProfiles(profile);
			}
			var scanner = new ClassPathBeanDefinitionScanner(context, false);
			scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));
			scanner.addIncludeFilter(new AnnotationTypeFilter(RestControllerAdvice.class));
			scanner.addIncludeFilter(new AssignableTypeFilter(ApiReviewConfiguration.class));
			scanner.scan("mastercookvn.mastercookvn");
			context.refresh();

			assertThat(context.getBeansWithAnnotation(RestController.class)).isEmpty();
			assertThat(context.getBeansWithAnnotation(RestControllerAdvice.class)).isEmpty();
			assertThat(context.getBeansOfType(ApiReviewConfiguration.class)).isEmpty();
		}
	}
}
