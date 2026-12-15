package mastercookvn.mastercookvn.contracts;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Reads and writes the stored contract snapshot, and derives the content version a customer confirms. */
@Component
public class ContractContents {
	private final JsonMapper json;

	@Lazy
	public ContractContents(JsonMapper json) {
		this.json = json;
	}


	public String write(ContractContent content) {
		return json.writeValueAsString(content);
	}


	public ContractContent read(String snapshot) {
		return json.readValue(snapshot, ContractContent.class);
	}


	public static String version(String snapshot) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256").digest(snapshot.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is required by every Java platform", exception);
		}
	}
}
