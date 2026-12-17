package mastercookvn.mastercookvn.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import mastercookvn.mastercookvn.application.ApplicationException.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class DishImagesTest {
	@ParameterizedTest
	@ValueSource(strings = {"http://example.com/a.jpg?width=500", "HTTPS://example.com/a%20b.jpg?q=%2F#photo",
			"https://xn--bcher-kva.example/a.jpg", "https://example.com:1/a", "https://example.com:65535/a"})
	void preservesValidUrls(String value) {
		assertThat(DishImages.normalizeExternalUrl(value)).isEqualTo(value);
	}


	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = {" ", "\t\n", "\u2003"})
	void blankMeansNoImage(String value) {
		assertThat(DishImages.normalizeExternalUrl(value)).isNull();
	}


	@Test
	void trimsOuterWhitespaceWithoutUpgradingHttp() {
		assertThat(DishImages.normalizeExternalUrl(" \thttp://example.com/a.jpg?x=1 \n"))
				.isEqualTo("http://example.com/a.jpg?x=1");
	}


	@ParameterizedTest
	@ValueSource(strings = {"/a.jpg", "//example.com/a.jpg", "https:///a.jpg", "https://", "https://u:p@example.com/a",
			"https://u@example.com/a", "https://@example.com/a", "file:///a.jpg", "data:image/png,abc",
			"javascript:alert(1)", "https://example.com/a b", "https://example.com/a\nb", "https://example.com/a\tb",
			"https://example.com/a\u0000b", "https://example.com/a\u007fb", "https://example.com/a\u2003b",
			"https://example.com/%zz", "https://example.com:0/a", "https://example.com:65536/a",
			"https://example.com:-1/a", "https://example.com:abc/a", "https://bücher.example/a"})
	void rejectsInvalidUrlsWithStablePublicError(String value) {
		assertThatThrownBy(() -> DishImages.normalizeExternalUrl(value))
				.isInstanceOfSatisfying(InvalidDishImageException.class, failure -> {
					assertThat(failure.kind()).isEqualTo(Kind.INVALID_INPUT);
					assertThat(failure.code()).isEqualTo("INVALID_DISH_IMAGE");
					assertThat(failure.getMessage()).isEqualTo("Nguồn ảnh món không hợp lệ.");
				});
	}


	@Test
	void rejectsTwoSourcesButAcceptsEachSingleSourceOrNeither() {
		UUID imageId = UUID.randomUUID();
		assertThatThrownBy(() -> DishImages.validateSources(imageId, "https://example.com/a"))
				.isInstanceOf(InvalidDishImageException.class);
		assertThatCode(() -> DishImages.validateSources(imageId, null)).doesNotThrowAnyException();
		assertThatCode(() -> DishImages.validateSources(null, "https://example.com/a")).doesNotThrowAnyException();
		assertThatCode(() -> DishImages.validateSources(null, null)).doesNotThrowAnyException();
		assertThatCode(() -> DishImages.validateSources(imageId, " ")).doesNotThrowAnyException();
	}
}
