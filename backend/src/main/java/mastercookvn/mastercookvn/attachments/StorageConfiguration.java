package mastercookvn.mastercookvn.attachments;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.storage")
public record StorageConfiguration(String endpoint, String bucket, String accessKey, String secretKey, String region) {
}
