/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.configuration;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import javax.json.JsonObject;

import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.google.common.base.Preconditions;
import com.google.common.primitives.Bytes;

import ch.post.it.evoting.cryptolib.api.exceptions.GeneralCryptoLibException;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2Hash;
import ch.post.it.evoting.securedatamanager.config.commons.utils.JsonUtils;
import ch.post.it.evoting.securedatamanager.services.application.exception.ResourceNotFoundException;
import ch.post.it.evoting.securedatamanager.services.domain.model.status.Status;
import ch.post.it.evoting.securedatamanager.services.domain.model.status.SynchronizeStatus;
import ch.post.it.evoting.securedatamanager.services.infrastructure.JsonConstants;
import ch.post.it.evoting.securedatamanager.services.infrastructure.electoralauthority.ElectoralAuthorityRepository;
import ch.post.it.evoting.securedatamanager.services.infrastructure.service.ConfigurationEntityStatusService;

@Service
@ConditionalOnProperty("role.isConfig")
public class ElectoralBoardConfigService {
	private static final Logger LOGGER = LoggerFactory.getLogger(ElectoralBoardConfigService.class);

	private final ElectoralAuthorityRepository electoralAuthorityRepository;
	private final ConfigurationEntityStatusService statusService;
	private final ElectoralBoardConstitutionService electoralBoardConstitutionService;
	private final Argon2 argon2;

	public ElectoralBoardConfigService(final ElectoralAuthorityRepository electoralAuthorityRepository,
			final ConfigurationEntityStatusService statusService,
			final ElectoralBoardConstitutionService electoralBoardConstitutionService,
			@Qualifier("argon2Standard")
			final Argon2 argon2) {
		this.electoralAuthorityRepository = electoralAuthorityRepository;
		this.statusService = statusService;
		this.electoralBoardConstitutionService = electoralBoardConstitutionService;
		this.argon2 = argon2;
	}

	/**
	 * Constitutes the electoral board and updates the electoral authority status.
	 *
	 * @param electionEventId                the election event id
	 * @param electoralAuthorityId           the electoral authority id
	 * @param electoralBoardMembersPasswords the electoral board members' passwords
	 * @return true if constitution and update operations were successful, false otherwise.
	 */
	public boolean constitute(final String electionEventId, final String electoralAuthorityId, final List<char[]> electoralBoardMembersPasswords) {
		validateUUID(electionEventId);
		validateUUID(electoralAuthorityId);

		checkNotNull(electoralBoardMembersPasswords);
		electoralBoardMembersPasswords.forEach(Preconditions::checkNotNull);
		final List<char[]> passwords = electoralBoardMembersPasswords.stream().map(char[]::clone).toList();
		checkArgument(passwords.size() >= 2);
		// Wipe the passwords after usage
		electoralBoardMembersPasswords.forEach(pw -> Arrays.fill(pw, '0'));

		LOGGER.debug("Constituting electoral board... [electionEventId: {}, electoralAuthorityId: {}]", electionEventId, electoralAuthorityId);

		final List<byte[]> hashes = hashElectoralBoardMembersPasswords(passwords);

		LOGGER.debug("Hashed electoral board members passwords. [electionEventId: {}, electoralAuthorityId: {}]", electionEventId, electoralAuthorityId);

		electoralBoardConstitutionService.constitute(electionEventId, passwords, hashes);

		if (updateElectoralAuthorityStatus(electoralAuthorityId)) {
			LOGGER.info("Constitute electoral board successful. [electionEventId: {}, electoralAuthorityId: {}]", electionEventId,
					electoralAuthorityId);
			return true;
		} else {
			LOGGER.error("Constitute electoral board unsuccessful. [electionEventId: {}, electoralAuthorityId: {}]", electionEventId,
					electoralAuthorityId);
			return false;
		}
	}

	/**
	 * Hashes the passwords of the electoral board members.
	 *
	 * @param electoralBoardMembersPasswords the passwords of the electoral board members. Must be a valid EBPassword and non-null.
	 * @return the hashes of the passwords.
	 * @throws NullPointerException  if the passwords are null.
	 * @throws IllegalStateException if any password is invalid.
	 */
	private List<byte[]> hashElectoralBoardMembersPasswords(final List<char[]> electoralBoardMembersPasswords) {
		checkNotNull(electoralBoardMembersPasswords);

		return electoralBoardMembersPasswords.stream().parallel()
				.map(this::hashEBPassword)
				.map(byte[]::clone)
				.toList();
	}

	/**
	 * Hashes a password using the Argon2id algorithm.
	 *
	 * @param password the password of an electoral board member. Must be non-null.
	 * @return the hash of the electoral board member's password.
	 */
	private byte[] hashEBPassword(final char[] password) {
		checkNotNull(password);
		final Argon2Hash hash = argon2.genArgon2id(toBytes(password));
		return Bytes.concat(hash.getTag(), hash.getSalt());
	}

	private byte[] toBytes(char[] chars) {
		CharBuffer charBuffer = CharBuffer.wrap(chars);
		ByteBuffer byteBuffer = StandardCharsets.UTF_8.encode(charBuffer);
		return Arrays.copyOfRange(byteBuffer.array(),
				byteBuffer.position(), byteBuffer.limit());
	}

	/**
	 * Change the state of the electoral authority from constituted to {@link Status#SIGNED} for a given election event and electoral authority id.
	 *
	 * @param electionEventId      the election event id.
	 * @param electoralAuthorityId the electoral authority unique id.
	 * @param privateKeyPEM        the private key pem
	 * @return true if the status is successfully changed to signed. Otherwise, false.
	 * @throws ResourceNotFoundException if the electoral authority is not found.
	 */
	public boolean sign(final String electionEventId, final String electoralAuthorityId, final String privateKeyPEM)
			throws ResourceNotFoundException, IOException, GeneralCryptoLibException {

		final JsonObject electoralAuthorityJson = loadElectoralAuthorityJsonObject(electoralAuthorityId);

		if (electoralAuthorityJson != null && electoralAuthorityJson.containsKey(JsonConstants.STATUS)) {
			final String status = electoralAuthorityJson.getString(JsonConstants.STATUS);
			if (Status.READY.name().equals(status)) {
				LOGGER.info("Changing the status of the electoral authority... [electionEventId: {}, electoralAuthorityId: {}]", electionEventId,
						electoralAuthorityId);
				statusService.updateWithSynchronizedStatus(Status.SIGNED.name(), electoralAuthorityId, electoralAuthorityRepository,
						SynchronizeStatus.PENDING);

				LOGGER.info("The electoral authority was successfully signed. [electionEventId: {}, electoralAuthorityId: {}]", electionEventId,
						electoralAuthorityId);

				return true;
			}
		}

		return false;
	}

	/**
	 * Updates the electoral authority status from {@link Status#LOCKED} to {@link Status#READY}.
	 *
	 * @param electoralAuthorityId the electoral authority id
	 */
	private boolean updateElectoralAuthorityStatus(final String electoralAuthorityId) {
		final String status;
		try {
			status = loadElectoralAuthorityJsonObject(electoralAuthorityId).getString("status");
		} catch (final ResourceNotFoundException e) {
			LOGGER.warn(String.format("Could not load the electoral authority JSON object. [electoralAuthorityId: %s]", electoralAuthorityId), e);
			return false;
		}
		if (!Status.LOCKED.name().equals(status)) {
			LOGGER.warn("Status of electoral authority is not LOCKED. [electoralAuthorityId: {}, status: {}]", electoralAuthorityId, status);
			return false;
		}

		statusService.update(Status.READY.name(), electoralAuthorityId, electoralAuthorityRepository);
		LOGGER.debug("Updated status of electoral authority from LOCKED to READY. [electoralAuthorityId: {}]", electoralAuthorityId);
		return true;
	}

	/**
	 * Loads the electoral authority json object.
	 *
	 * @param electoralAuthorityId the electoral authority id
	 * @return the electoral authority json object
	 * @throws ResourceNotFoundException if the electoral authority json object could not be retrieved.
	 */
	private JsonObject loadElectoralAuthorityJsonObject(final String electoralAuthorityId) throws ResourceNotFoundException {
		final String electoralAuthorityJSON = electoralAuthorityRepository.find(electoralAuthorityId);
		if (StringUtils.isEmpty(electoralAuthorityJSON) || JsonConstants.EMPTY_OBJECT.equals(electoralAuthorityJSON)) {
			throw new ResourceNotFoundException(String.format("Electoral Authority not found. [electoralAuthorityId: %s]", electoralAuthorityId));
		}
		return JsonUtils.getJsonObject(electoralAuthorityJSON);
	}

}
