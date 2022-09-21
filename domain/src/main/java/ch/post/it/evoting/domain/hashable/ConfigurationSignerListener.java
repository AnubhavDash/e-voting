/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.hashable;

import java.security.SignatureException;
import java.util.ArrayList;
import java.util.List;

import javax.xml.bind.Marshaller;

import ch.post.it.evoting.cryptoprimitives.domain.signature.Alias;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.signing.SignatureKeystore;
import ch.post.it.evoting.domain.ChannelSecurityContextData;
import ch.post.it.evoting.domain.xmlns.evotingconfig.Configuration;
import ch.post.it.evoting.domain.xmlns.evotingconfig.RegisterType;
import ch.post.it.evoting.domain.xmlns.evotingconfig.VoterType;

public class ConfigurationSignerListener extends Marshaller.Listener {
	private final Configuration configuration;
	private final SignatureKeystore<Alias> signatureService;
	private final List<Hashable> voterHashes = new ArrayList<>();

	public ConfigurationSignerListener(final Configuration configuration, final SignatureKeystore<Alias> signatureService) {
		this.configuration = configuration;
		this.signatureService = signatureService;
	}

	@Override
	public void beforeMarshal(final Object source) {
		super.beforeMarshal(source);
	}

	@Override
	public void afterMarshal(final Object source) {
		super.afterMarshal(source);

		if (source.getClass().equals(VoterType.class)) {
			voterHashes.add(calculateVoterHash(((VoterType) source)));
		}

		if (source.getClass().equals(RegisterType.class)) {
			final Hashable configurationHash = calculateConfigurationHash();
			signConfiguration(configuration, configurationHash);
		}
	}

	private Hashable calculateConfigurationHash() {
		return HashableContestConfigurationFactory.fromConfigurationStreamedVoters(configuration, voterHashes.stream().collect(
				HashableList.toHashableList()));
	}

	private Hashable calculateVoterHash(final VoterType source) {
		return HashableContestConfigurationFactory.fromVoter(source);
	}

	private void signConfiguration(final Configuration configuration, final Hashable configurationHash) {
		final Hashable additionalContextData = ChannelSecurityContextData.setupComponentConfig(configuration.getContest().getContestIdentification());
		try {
			configuration.setSignature(signatureService.generateSignature(configurationHash, additionalContextData));
		} catch (final SignatureException e) {
			throw new RuntimeException(e);
		}
	}

}