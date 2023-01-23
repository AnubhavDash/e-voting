/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.config.engine.commands.voters;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import ch.post.it.evoting.cryptolib.api.exceptions.GeneralCryptoLibException;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.domain.election.EncryptionParameters;
import ch.post.it.evoting.securedatamanager.EncryptionParametersPayloadService;

@Component
public class VotersHolderInitializer {

	private static final Logger LOGGER = LoggerFactory.getLogger(VotersHolderInitializer.class);

	private final EncryptionParametersPayloadService encryptionParametersPayloadService;

	public VotersHolderInitializer(final EncryptionParametersPayloadService encryptionParametersPayloadService) {
		this.encryptionParametersPayloadService = encryptionParametersPayloadService;

	}

	public VotersParametersHolder init(final VotersParametersHolder holder)
			throws GeneralCryptoLibException {

		LOGGER.info("Loading the datapacks properties...");

		final GqGroup encryptionGroup = encryptionParametersPayloadService.loadEncryptionGroup(holder.getEeid());
		final EncryptionParameters encryptionParameters = new EncryptionParameters(encryptionGroup.getP().toString(),
				encryptionGroup.getQ().toString(), encryptionGroup.getGenerator().getValue().toString());

		holder.setEncryptionParameters(encryptionParameters);

		return holder;
	}
}
