package ch.post.it.evoting.securedatamanager.configuration.setupvoting;

public class VotingCardSetGenerationStatusEvent {

	private final String verificationCardSetId;
	private final GenerationType generationType;

	public VotingCardSetGenerationStatusEvent(final String verificationCardSetId, final GenerationType generationType) {
		this.verificationCardSetId = verificationCardSetId;
		this.generationType = generationType;
	}

	public String getVerificationCardSetId() {
		return verificationCardSetId;
	}

	public GenerationType getType() {
		return generationType;
	}
}

