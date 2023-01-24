/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.batch.batch;

public class GeneratedVotingCardOutput {

	private String votingCardId;
	private String ballotId;
	private String electionEventId;
	private String verificationCardId;
	private String verificationCardSetId;
	private String startVotingKey;
	private String ballotCastingKey;
	private boolean failed;
	private boolean poisonPill;
	private Exception error;

	private GeneratedVotingCardOutput() {
		this.poisonPill = true;
	}

	private GeneratedVotingCardOutput(final Exception error) {
		this.failed = true;
		this.error = error;
	}

	private GeneratedVotingCardOutput(final String votingCardId, final String ballotId, final String electionEventId, final String verificationCardId,
			final String verificationCardSetId, final String startVotingKey, final String ballotCastingKey) {

		this.failed = false;
		this.votingCardId = votingCardId;
		this.ballotId = ballotId;
		this.electionEventId = electionEventId;
		this.verificationCardId = verificationCardId;
		this.verificationCardSetId = verificationCardSetId;
		this.startVotingKey = startVotingKey;
		this.ballotCastingKey = ballotCastingKey;
	}

	public static GeneratedVotingCardOutput error(final Exception error) {
		return new GeneratedVotingCardOutput(error);
	}

	public static GeneratedVotingCardOutput success(final String votingCardId, final String ballotId, final String electionEventId,
			final String verificationCardId, final String verificationCardSetId, final String startVotingKey, final String ballotCastingKey) {

		return new GeneratedVotingCardOutput(votingCardId, ballotId, electionEventId, verificationCardId, verificationCardSetId, startVotingKey,
				ballotCastingKey);
	}

	public static GeneratedVotingCardOutput poisonPill() {
		return new GeneratedVotingCardOutput();
	}

	public String getVotingCardId() {
		return votingCardId;
	}

	public String getBallotId() {
		return ballotId;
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

	public boolean isError() {
		return failed;
	}

	public Exception getError() {
		return error;
	}

	public boolean isPoisonPill() {
		return poisonPill;
	}

	@Override
	public String toString() {
		return "GeneratedVotingCardOutput{" + "votingCardId='" + votingCardId + '\''
				+ ", ballotId='" + ballotId + '\''
				+ ", electionEventId='" + electionEventId + '\''
				+ ", verificationCardId='" + verificationCardId + '\''
				+ ", verificationCardSetId='" + verificationCardSetId + '\''
				+ ", startVotingKey='" + startVotingKey + '\''
				+ ", ballotCastingKey='" + ballotCastingKey;
	}

}
