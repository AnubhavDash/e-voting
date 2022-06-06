/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponents.keymanagement;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.nio.file.Files.readAllBytes;
import static java.text.MessageFormat.format;
import static java.util.Arrays.fill;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.security.KeyManagementException;
import java.security.KeyStore.PasswordProtection;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.locks.Lock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.integration.support.locks.LockRegistry;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Transactional(noRollbackFor = { NoSuchFileException.class, IOException.class }, rollbackFor = KeyManagementException.class)
@Service
public class NodeKeysActivator {

	private static final Logger LOGGER = LoggerFactory.getLogger(NodeKeysActivator.class);

	private final LockRegistry nodeLockRegistry;
	@Value("${key.node.id}")
	String nodeId;

	public NodeKeysActivator(final LockRegistry registry) {
		this.nodeLockRegistry = registry;
	}

	private static PasswordProtection loadPassword(final Path file) throws IOException {
		if (LOGGER.isDebugEnabled()) {
			LOGGER.debug(format("Loading password from file ''{0}''...", file));
		}
		final ByteBuffer bytes = ByteBuffer.wrap(readAllBytes(file));
		try {
			final CharBuffer chars = StandardCharsets.UTF_8.decode(bytes);
			try {
				if (LOGGER.isDebugEnabled()) {
					LOGGER.debug(format("Password has been loaded from file ''{0}''.", file));
				}
				return new PasswordProtection(chars.array());
			} finally {
				fill(chars.array(), '\u0000');
			}
		} finally {
			fill(bytes.array(), (byte) 0);
		}
	}

	@SuppressWarnings("squid:S2222")
	@Retryable(value = TimeoutException.class, maxAttempts = 5, backoff = @Backoff(delay = 1000, multiplier = 2, random = true))
	public void activateNodeKeys(final Path keyStoreFile, final String nodeAlias, final Path passwordFile)
			throws IOException, InterruptedException, TimeoutException {

		checkNotNull(keyStoreFile);
		checkNotNull(passwordFile);

		//A node level lock across all instances.
		final Lock nodeLock = nodeLockRegistry.obtain(LockKey.NODE_KEY.getKey());

		final PasswordProtection password = loadPassword(passwordFile);
		checkNotNull(password, "Password cannot be empty {} see file : ", passwordFile);

		//The lock is released in the final section
		if (nodeLock.tryLock(5, TimeUnit.SECONDS)) {
			LOGGER.info("Acquired lock for node {}", nodeId);
			try {
			} finally {
				nodeLock.unlock();
				LOGGER.info("Destroyed instance password file and removed password from memory. Released node lock");
			}
		} else {
			LOGGER.info("Failed to acquire lock");
			throw new TimeoutException("Failed to acquire node lock");
		}
	}
}
