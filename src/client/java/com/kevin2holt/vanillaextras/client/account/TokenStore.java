package com.kevin2holt.vanillaextras.client.account;

import com.kevin2holt.vanillaextras.VanillaExtras;
import net.fabricmc.loader.api.FabricLoader;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;

// Keeps the Microsoft refresh token for one-click re-login, encrypted with AES-GCM. The key lives
// in a separate file that only your user account can read where the system supports file
// permissions (Linux, macOS). This stops casual snooping and accidental sharing of the config
// folder, but anyone who can read both files can still use the token, so "Forget saved sign-in"
// deletes both. The token is only ever sent to Microsoft's sign-in service.
public final class TokenStore {
	private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve(VanillaExtras.MOD_ID + "-account");
	private static final Path KEY_FILE = FOLDER.resolve("key.bin");
	private static final Path TOKEN_FILE = FOLDER.resolve("token.bin");
	private static final String CIPHER = "AES/GCM/NoPadding";
	private static final int KEY_BITS = 256;
	private static final int NONCE_BYTES = 12;
	private static final int TAG_BITS = 128;


	private TokenStore() {
	}


	public static boolean hasSavedToken() {

		return Files.exists(TOKEN_FILE) && Files.exists(KEY_FILE);
	}


	public static void save(String refreshToken) {

		try {
			createPrivateFolder();
			SecretKey key = loadOrCreateKey();

			byte[] nonce = new byte[NONCE_BYTES];
			new SecureRandom().nextBytes(nonce);
			Cipher cipher = Cipher.getInstance(CIPHER);
			cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
			byte[] encrypted = cipher.doFinal(refreshToken.getBytes(StandardCharsets.UTF_8));

			byte[] fileBytes = new byte[NONCE_BYTES + encrypted.length];
			System.arraycopy(nonce, 0, fileBytes, 0, NONCE_BYTES);
			System.arraycopy(encrypted, 0, fileBytes, NONCE_BYTES, encrypted.length);
			writePrivate(TOKEN_FILE, Base64.getEncoder().encode(fileBytes));
		} catch (IOException | GeneralSecurityException exception) {
			VanillaExtras.LOGGER.error("Could not save the sign-in token", exception);
		}
	}


	// The saved token, or null if there is none or it can't be read
	public static String load() {

		if (!hasSavedToken()) {
			return null;
		}

		try {
			byte[] fileBytes = Base64.getDecoder().decode(Files.readAllBytes(TOKEN_FILE));
			SecretKey key = new SecretKeySpec(Base64.getDecoder().decode(Files.readAllBytes(KEY_FILE)), "AES");

			Cipher cipher = Cipher.getInstance(CIPHER);
			cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, Arrays.copyOf(fileBytes, NONCE_BYTES)));
			byte[] decrypted = cipher.doFinal(fileBytes, NONCE_BYTES, fileBytes.length - NONCE_BYTES);
			return new String(decrypted, StandardCharsets.UTF_8);
		} catch (IOException | GeneralSecurityException | IllegalArgumentException exception) {
			VanillaExtras.LOGGER.warn("Could not read the saved sign-in token", exception);
			return null;
		}
	}


	public static void forget() {

		try {
			Files.deleteIfExists(TOKEN_FILE);
			Files.deleteIfExists(KEY_FILE);
		} catch (IOException exception) {
			VanillaExtras.LOGGER.error("Could not delete the saved sign-in token", exception);
		}
	}



	private static SecretKey loadOrCreateKey() throws IOException, GeneralSecurityException {

		if (Files.exists(KEY_FILE)) {
			return new SecretKeySpec(Base64.getDecoder().decode(Files.readAllBytes(KEY_FILE)), "AES");
		}

		KeyGenerator generator = KeyGenerator.getInstance("AES");
		generator.init(KEY_BITS);
		SecretKey key = generator.generateKey();
		writePrivate(KEY_FILE, Base64.getEncoder().encode(key.getEncoded()));
		return key;
	}


	private static void createPrivateFolder() throws IOException {

		Files.createDirectories(FOLDER);
		try {
			Files.setPosixFilePermissions(FOLDER, PosixFilePermissions.fromString("rwx------"));
		} catch (UnsupportedOperationException notPosix) {
			// Windows: the folder keeps the user profile's own permissions
		}
	}


	private static void writePrivate(Path path, byte[] bytes) throws IOException {

		Files.write(path, bytes);
		try {
			Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"));
		} catch (UnsupportedOperationException notPosix) {
			// Windows: see createPrivateFolder
		}
	}
}
