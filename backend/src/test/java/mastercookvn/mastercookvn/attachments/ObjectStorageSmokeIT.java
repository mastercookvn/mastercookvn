package mastercookvn.mastercookvn.attachments;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.Upload;

@EnabledIfEnvironmentVariable(named = "STORAGE_SMOKE", matches = "true")
class ObjectStorageSmokeIT {
	@Test
	void uploadAndReadBackExactBytes() throws Exception {
		var configuration = new StorageConfiguration(System.getenv("STORAGE_ENDPOINT"), System.getenv("STORAGE_BUCKET"),
				System.getenv("STORAGE_ACCESS_KEY"), System.getenv("STORAGE_SECRET_KEY"), "us-east-1");
		var storage = new S3ObjectStorage(configuration);
		String key = "backend-smoke/" + UUID.randomUUID();
		byte[] bytes = "MastercookVN storage round-trip".getBytes(StandardCharsets.UTF_8);
		try {
			storage.put(key,
					new Upload("smoke.txt", "text/plain", bytes.length, () -> new ByteArrayInputStream(bytes)));
			try (var client = HttpClient.newHttpClient()) {
				var response = client.send(HttpRequest
						.newBuilder(URI.create(System.getenv("STORAGE_PUBLIC_BASE_URL") + "/" + key)).GET().build(),
						HttpResponse.BodyHandlers.ofByteArray());
				assertThat(response.statusCode()).isEqualTo(200);
				assertThat(response.body()).isEqualTo(bytes);
				assertThat(response.headers().firstValue("content-type")).contains("text/plain");
			}
		} finally {
			storage.delete(key);
		}
	}
}
