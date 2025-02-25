/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

public class JarHashLogger {

	private JarHashLogger() {
		// Avoid instantiation.
	}

	public static String getFingerprintLogMessage(final Path jarPath) throws IOException, NoSuchAlgorithmException {

		final String fingerprint = computeJarHash(jarPath);

		return String.format("JAR SHA-256 Fingerprint. [path: %s, hash: %s]", jarPath, fingerprint);
	}

	private static String computeJarHash(final Path runningJarPath) throws IOException, NoSuchAlgorithmException {
		final byte[] byteArray = Files.readAllBytes(runningJarPath);

		final MessageDigest messageDigest = MessageDigest.getInstance("SHA-256");

		final byte[] digest = messageDigest.digest(byteArray);
		final String sha256Fingerprint = HexFormat.of().formatHex(digest);

		return sha256Fingerprint.toLowerCase(Locale.ENGLISH);
	}
}