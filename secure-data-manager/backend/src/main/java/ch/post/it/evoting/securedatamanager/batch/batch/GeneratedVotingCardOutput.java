/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.batch.batch;

import ch.post.it.evoting.securedatamanager.config.commons.config.model.authentication.ExtendedAuthInformation;

public class GeneratedVotingCardOutput {

	private String votingCardId;
	private String votingCardSetId;
	private String ballotId;
	private String ballotBoxId;
	private String credentialId;
	private String electionEventId;
	private String verificationCardId;
	private String verificationCardSetId;
	private String startVotingKey;
	private String ballotCastingKey;
	private ExtendedAuthInformation extendedAuthInformation;
	private boolean failed;
	private boolean poisonPill;
	private Exception error;

	private GeneratedVotingCardOutput(final Exception error) {
		this.failed = true;
		this.error = error;
	}

	private GeneratedVotingCardOutput() {
		this.poisonPill = true;
	}

	private GeneratedVotingCardOutput(final String votingCardId, final String votingCardSetId, final String ballotId, final String ballotBoxId,
			final String credentialId, final String electionEventId, final String verificationCardId, final String verificationCardSetId,
			final String startVotingKey, final String ballotCastingKey,
			final ExtendedAuthInformation extendedAuthInformation) {
		this.failed = false;

		this.votingCardId = votingCardId;
		this.votingCardSetId = votingCardSetId;
		this.ballotId = ballotId;
		this.ballotBoxId = ballotBoxId;
		this.credentialId = credentialId;
		this.electionEventId = electionEventId;
		this.verificationCardId = verificationCardId;
		this.verificationCardSetId = verificationCardSetId;
		this.startVotingKey = startVotingKey;
		this.ballotCastingKey = ballotCastingKey;
		this.extendedAuthInformation = extendedAuthInformation;
	}

	public static GeneratedVotingCardOutput error(final Exception error) {
		return new GeneratedVotingCardOutput(error);
	}

	public static GeneratedVotingCardOutput success(final String votingCardId, final String votingCardSetId, final String ballotId,
			final String ballotBoxId, final String credentialId, final String electionEventId, final String verificationCardId,
			final String verificationCardSetId, final String startVotingKey, final String ballotCastingKey,
			final ExtendedAuthInformation extendedAuthInformation) {
		return new GeneratedVotingCardOutput(votingCardId, votingCardSetId, ballotId, ballotBoxId, credentialId, electionEventId, verificationCardId,
				verificationCardSetId, startVotingKey, ballotCastingKey, extendedAuthInformation);
	}

	public static GeneratedVotingCardOutput poisonPill() {
		return new GeneratedVotingCardOutput();
	}

	public String getVotingCardId() {
		return votingCardId;
	}

	public String getVotingCardSetId() {
		return votingCardSetId;
	}

	public String getBallotId() {
		return ballotId;
	}

	public String getBallotBoxId() {
		return ballotBoxId;
	}

	public String getCredentialId() {
		return credentialId;
	}

	public String getElectionEventId() {
		return electionEventId;
	}

	public String getVerificationCardId() {
		return verificationCardId;
	}

	public String getVerificationCardSetId() {
		return verificationCardSetId;
	}

	public String getStartVotingKey() {
		return startVotingKey;
	}

	public String getBallotCastingKey() {
		return ballotCastingKey;
	}

	public ExtendedAuthInformation getExtendedAuthInformation() {
		return extendedAuthInformation;
	}

	public boolean isError() {
		return failed;
	}

	public Exception getError() {
		return error;
	}

	@Override
	public String toString() {
		final String sb = "GeneratedVotingCardOutput{" + "votingCardId='" + votingCardId + '\''
				+ ", votingCardSetId='" + votingCardSetId + '\''
				+ ", ballotId='" + ballotId + '\''
				+ ", ballotBoxId='" + ballotBoxId + '\''
				+ ", credentialId='" + credentialId + '\''
				+ ", electionEventId='" + electionEventId + '\''
				+ ", verificationCardId='" + verificationCardId + '\''
				+ ", verificationCardSetId='" + verificationCardSetId + '\''
				+ ", startVotingKey='" + startVotingKey + '\''
				+ ", ballotCastingKey='" + ballotCastingKey + '\''
				+ ", extendedAuthInformation=" + extendedAuthInformation;
		return sb;
	}

	public boolean isPoisonPill() {
		return poisonPill;
	}

}
