/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared;

import static com.google.common.base.Preconditions.checkArgument;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Objects;
import java.util.regex.Pattern;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;

import ch.post.it.evoting.evotinglibraries.domain.ConversionUtils;
import ch.post.it.evoting.evotinglibraries.domain.signature.Alias;

@Repository
public class KeystoreRepository {

	private static final String SIGNING_KEYSTORE_FILENAME = "signing_keystore_sdm_";
	private static final String SIGNING_PW_FILENAME = "signing_pw_sdm_";
	private final Path keystoreLocationConfig;
	private final Path keystorePasswordLocationConfig;
	private final Alias configAlias;
	private final Path keystoreLocationTally;
	private final Path keystorePasswordLocationTally;
	private final Alias tallyAlias;

	public KeystoreRepository(
			@Value("${direct.trust.keystore.location.config:}")
			final Path keystoreLocationConfig,
			@Value("${direct.trust.keystore.password.location.config:}")
			final Path keystorePasswordLocationConfig,
			@Value("${direct.trust.keystore.location.tally:}")
			final Path keystoreLocationTally,
			@Value("${direct.trust.keystore.password.location.tally:}")
			final Path keystorePasswordLocationTally) throws IOException {
		this.keystoreLocationConfig = keystoreLocationConfig;
		this.keystorePasswordLocationConfig = keystorePasswordLocationConfig;
		this.configAlias = Alias.SDM_CONFIG;
		this.keystoreLocationTally = keystoreLocationTally;
		this.keystorePasswordLocationTally = keystorePasswordLocationTally;
		this.tallyAlias = Alias.SDM_TALLY;

		if (Objects.nonNull(keystoreLocationConfig) || Objects.nonNull(keystorePasswordLocationConfig)) {
			validateKeystoreLocations(keystoreLocationConfig, keystorePasswordLocationConfig);
		}
		if (Objects.nonNull(keystoreLocationTally) || Objects.nonNull(keystorePasswordLocationTally)) {
			validateKeystoreLocations(keystoreLocationTally, keystorePasswordLocationTally);
		}
	}

	/**
	 * @return the input stream containing the config keystore.
	 * @throws IOException if an I/O error occurs during the creation of the input stream.
	 */
	public InputStream getConfigKeyStore() throws IOException {
		return Files.newInputStream(keystoreLocationConfig);
	}

	/**
	 * @return a new {@code char} array containing the config keystore password characters.
	 * @throws IOException if an I/O error occurs reading the config keystore password.
	 */
	public char[] getConfigKeystorePassword() throws IOException {
		final byte[] passwordBytes = Files.readAllBytes(keystorePasswordLocationConfig);
		final char[] passwordChars = ConversionUtils.byteArrayToCharArray(passwordBytes);
		Arrays.fill(passwordBytes, (byte) 0);

		return passwordChars;
	}

	/**
	 * @return the config keystore alias {@link Alias#SDM_CONFIG}.
	 */
	public Alias getConfigKeystoreAlias() {
		return configAlias;
	}

	/**
	 * @return the input stream containing the tally keystore.
	 * @throws IOException if an I/O error occurs during the creation of the input stream.
	 */
	public InputStream getTallyKeyStore() throws IOException {
		return Files.newInputStream(keystoreLocationTally);
	}

	/**
	 * @return a new {@code char} array containing the tally keystore password characters.
	 * @throws IOException if an I/O error occurs reading the tally keystore password.
	 */
	public char[] getTallyKeystorePassword() throws IOException {
		final byte[] passwordBytes = Files.readAllBytes(keystorePasswordLocationTally);
		final char[] passwordChars = ConversionUtils.byteArrayToCharArray(passwordBytes);
		Arrays.fill(passwordBytes, (byte) 0);

		return passwordChars;
	}

	/**
	 * @return the tally keystore alias {@link Alias#SDM_TALLY}.
	 */
	public Alias getTallyKeystoreAlias() {
		return tallyAlias;
	}

	private void validateKeystoreLocations(final Path keystoreLocation, final Path keystorePasswordLocation) throws IOException {
		final Path keystoreLocationPath = keystoreLocation.toRealPath(LinkOption.NOFOLLOW_LINKS);
		checkArgument(Files.isRegularFile(keystoreLocationPath), "The given keystore location is not a file. [path: %s]", keystoreLocationPath);

		final Pattern signingKeystoreFilenamePattern = getSigningFilenamePattern(SIGNING_KEYSTORE_FILENAME, Constants.P12);
		checkArgument(signingKeystoreFilenamePattern.matcher(keystoreLocation.toString()).matches(),
				"The given keystore location does not have the correct filename or extension. [pattern: <prefix>%s<suffix>%s, path: %s]",
				SIGNING_KEYSTORE_FILENAME, Constants.P12, keystoreLocationPath);
		final Path keystorePasswordLocationPath = keystorePasswordLocation.toRealPath(LinkOption.NOFOLLOW_LINKS);
		checkArgument(Files.isRegularFile(keystorePasswordLocationPath), "The given keystore password location is not a file. [path: %s]",
				keystorePasswordLocationPath);

		final Pattern signingPwFilenamePattern = getSigningFilenamePattern(SIGNING_PW_FILENAME, Constants.TXT);
		checkArgument(signingPwFilenamePattern.matcher(keystorePasswordLocation.toString()).matches(),
				"The given keystore password location does not have the correct filename or extension. [pattern: <prefix>%s<suffix>%s, path: %s]",
				SIGNING_PW_FILENAME, Constants.TXT, keystorePasswordLocation);
	}

	private Pattern getSigningFilenamePattern(final String filename, final String extension) {
		return Pattern.compile(String.format(".*%s.*\\%s$", filename, extension));
	}
}
