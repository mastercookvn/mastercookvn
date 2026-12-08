package mastercookvn.mastercookvn.attachments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class AttachmentUrlsTest {
	@Test
	void joinsConfiguredBaseAndEncodedKey() {
		AttachmentUrls urls = new AttachmentUrls("https://bucket.example.test/prod//");

		assertThat(urls.urlFor(attachment("/dishes/gà hấp#1.png")))
				.isEqualTo("https://bucket.example.test/prod/dishes/g%C3%A0%20h%E1%BA%A5p%231.png");
	}


	@Test
	void returnsNullWithoutAttachmentKeyOrConfiguredStorage() {
		AttachmentUrls configured = new AttachmentUrls("https://bucket.example.test");

		assertThat(configured.urlFor(null)).isNull();
		assertThat(configured.urlFor(attachment(null))).isNull();
		assertThat(configured.urlFor(attachment(" "))).isNull();
		assertThat(new AttachmentUrls("").urlFor(attachment("dishes/a.png"))).isNull();
		assertThat(new AttachmentUrls(null).urlFor(attachment("dishes/a.png"))).isNull();
	}


	@Test
	void rejectsInvalidStorageAddressAtStartup() {
		assertThatThrownBy(() -> new AttachmentUrls("bucket.example.test"))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new AttachmentUrls("ftp://bucket.example.test"))
				.isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> new AttachmentUrls("https://bucket.example.test/?signed=1"))
				.isInstanceOf(IllegalArgumentException.class);
	}


	private static Attachment attachment(String key) {
		Attachment attachment = new Attachment();
		attachment.setStorageKey(key);
		return attachment;
	}
}
