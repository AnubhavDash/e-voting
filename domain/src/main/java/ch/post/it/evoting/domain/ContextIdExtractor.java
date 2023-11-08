/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain;

import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Arrays;

import ch.post.it.evoting.domain.configuration.ControlComponentKeyGenerationRequestPayload;
import ch.post.it.evoting.domain.configuration.setupvoting.LongVoteCastReturnCodesAllowListResponsePayload;
import ch.post.it.evoting.domain.configuration.setupvoting.SetupComponentLVCCAllowListPayload;
import ch.post.it.evoting.evotinglibraries.domain.mixnet.ElectionEventContextPayload;
import ch.post.it.evoting.evotinglibraries.domain.returncodes.SetupComponentVerificationDataPayload;

/**
 * Utility class that constructs context ids for each different payload used in messages exchanged between the voting-server and the
 * control-components.
 */
public class ContextIdExtractor {

	private ContextIdExtractor() {
		// Intentionally left blank.
	}

	/**
	 * Extracts the context id for the {@link ElectionEventContextPayload}.
	 *
	 * @param electionEventContextPayload the payload from which to extract the context id.
	 * @return the corresponding context id.
	 */
	public static String extract(final ElectionEventContextPayload electionEventContextPayload) {
		checkNotNull(electionEventContextPayload);
		return electionEventContextPayload.getElectionEventContext().electionEventId();
	}

	/**
	 * Extracts the context id for the {@link ControlComponentKeyGenerationRequestPayload}.
	 *
	 * @param controlComponentKeyGenerationRequestPayload the payload from which to extract the context id.
	 * @return the corresponding context id.
	 */
	public static String extract(final ControlComponentKeyGenerationRequestPayload controlComponentKeyGenerationRequestPayload) {
		checkNotNull(controlComponentKeyGenerationRequestPayload);
		return controlComponentKeyGenerationRequestPayload.electionEventId();
	}

	/**
	 * Extracts the context id for the {@link SetupComponentVerificationDataPayload}.
	 *
	 * @param setupComponentVerificationDataPayload the payload from which to extract the context id.
	 * @return the corresponding context id.
	 */
	public static String extract(final SetupComponentVerificationDataPayload setupComponentVerificationDataPayload) {
		checkNotNull(setupComponentVerificationDataPayload);

		final String electionEventId = setupComponentVerificationDataPayload.getElectionEventId();
		final String verificationCardSetId = setupComponentVerificationDataPayload.getVerificationCardSetId();
		final int chunkId = setupComponentVerificationDataPayload.getChunkId();

		return String.join("-", electionEventId, verificationCardSetId, String.valueOf(chunkId));
	}

	/**
	 * Extracts the context id for the {@link SetupComponentLVCCAllowListPayload}.
	 *
	 * @param setupComponentLVCCAllowListPayload the payload from which to extract the context id.
	 * @return the corresponding context id.
	 */
	public static String extract(SetupComponentLVCCAllowListPayload setupComponentLVCCAllowListPayload) {
		checkNotNull(setupComponentLVCCAllowListPayload);

		final String electionEventId = setupComponentLVCCAllowListPayload.getElectionEventId();
		final String verificationCardSetId = setupComponentLVCCAllowListPayload.getVerificationCardSetId();

		return String.join("-", Arrays.asList(electionEventId, verificationCardSetId));
	}

	/**
	 * Extracts the context id for the {@link LongVoteCastReturnCodesAllowListResponsePayload}.
	 *
	 * @param longVoteCastReturnCodesAllowListResponsePayload the payload from which to extract the context id.
	 * @return the corresponding context id.
	 */
	public static String extract(final LongVoteCastReturnCodesAllowListResponsePayload longVoteCastReturnCodesAllowListResponsePayload) {
		checkNotNull(longVoteCastReturnCodesAllowListResponsePayload);

		final String electionEventId = longVoteCastReturnCodesAllowListResponsePayload.electionEventId();
		final String verificationCardSetId = longVoteCastReturnCodesAllowListResponsePayload.verificationCardSetId();

		return String.join("-", Arrays.asList(electionEventId, verificationCardSetId));
	}
}

