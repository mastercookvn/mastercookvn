package mastercookvn.mastercookvn.accounts;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Arrays;
import java.util.Set;

final class BootstrapPasswordFile {
	private static final int MAXIMUM_FILE_BYTES = 4096;

	private BootstrapPasswordFile() {
	}


	static String read(Path path) {
		try {
			validateFile(path);
			try (var input = Files.newInputStream(path, LinkOption.NOFOLLOW_LINKS)) {
				byte[] bytes = input.readNBytes(MAXIMUM_FILE_BYTES + 1);
				try {
					return decodePassword(bytes);
				} finally {
					Arrays.fill(bytes, (byte) 0);
				}
			}
		} catch (IOException | UnsupportedOperationException exception) {
			throw new IllegalStateException("Unable to read a secure bootstrap password file.");
		}
	}


	private static void validateFile(Path path) throws IOException {
		if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
			throw new IllegalStateException("Bootstrap password must be a regular, owner-only file.");
		}
		Set<PosixFilePermission> permissions = Files.getPosixFilePermissions(path, LinkOption.NOFOLLOW_LINKS);
		if (!Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE).containsAll(permissions)) {
			throw new IllegalStateException("Bootstrap password file permissions must be owner-only.");
		}
	}


	private static String decodePassword(byte[] bytes) {
		String password = new String(bytes, StandardCharsets.UTF_8);
		if (bytes.length == 0 || bytes.length > MAXIMUM_FILE_BYTES
				|| !Arrays.equals(bytes, password.getBytes(StandardCharsets.UTF_8))) {
			throw new IllegalStateException("Bootstrap password file has invalid content.");
		}
		AccountIdentityPolicy.validateNewPassword(password);
		return password;
	}
}
