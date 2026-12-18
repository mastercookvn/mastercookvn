package mastercookvn.mastercookvn.attachments;

import java.io.IOException;
import java.net.URI;
import java.util.stream.Stream;
import mastercookvn.mastercookvn.attachments.AttachmentDtos.Upload;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Lazy
@Component
@Profile("!api-review")
@EnableConfigurationProperties(StorageConfiguration.class)
public class S3ObjectStorage implements ObjectStorage {
	private final StorageConfiguration configuration;

	public S3ObjectStorage(StorageConfiguration configuration) {
		this.configuration = configuration;
	}


	@Override
	public void put(String key, Upload upload) {
		try (var client = client(); var stream = upload.content().getInputStream()) {
			client.putObject(
					request -> request.bucket(configuration.bucket()).key(key).contentType(upload.contentType()),
					RequestBody.fromInputStream(stream, upload.size()));
		} catch (IOException exception) {
			throw new IllegalStateException("Không đọc được nội dung để lưu trữ.", exception);
		}
	}


	@Override
	public void delete(String key) {
		try (var client = client()) {
			client.deleteObject(request -> request.bucket(configuration.bucket()).key(key));
		}
	}


	private S3Client client() {
		if (Stream.of(configuration.endpoint(), configuration.bucket(), configuration.accessKey(),
				configuration.secretKey()).anyMatch(value -> value == null || value.isBlank())) {
			throw new IllegalStateException("Chưa cấu hình đầy đủ dịch vụ lưu trữ tệp.");
		}
		return S3Client.builder().endpointOverride(URI.create(configuration.endpoint()))
				.region(Region.of(configuration.region())).forcePathStyle(true)
				.credentialsProvider(StaticCredentialsProvider
						.create(AwsBasicCredentials.create(configuration.accessKey(), configuration.secretKey())))
				.build();
	}
}
