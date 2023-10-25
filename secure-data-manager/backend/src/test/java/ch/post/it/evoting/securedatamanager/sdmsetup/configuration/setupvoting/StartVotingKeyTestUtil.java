/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.sdmsetup.configuration.setupvoting;

import ch.post.it.evoting.cryptoprimitives.math.Random;
import ch.post.it.evoting.cryptoprimitives.math.RandomFactory;
import ch.post.it.evoting.evotinglibraries.domain.common.Constants;
import ch.post.it.evoting.evotinglibraries.domain.common.StartVotingKeyAlphabet;

public class StartVotingKeyTestUtil {

	private static final Random random = RandomFactory.createRandom();

	private StartVotingKeyTestUtil() {
		// intentionally left blank.
	}

	public static String genRandomSVK() {
		return new GenRandomSVKAlgorithm(random).genRandomSVK(Constants.SVK_LENGTH, StartVotingKeyAlphabet.getInstance());
	}
}
