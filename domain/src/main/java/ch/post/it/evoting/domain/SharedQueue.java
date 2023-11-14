/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain;

public class SharedQueue {
	public static final String CREATE_LVCC_SHARE_HASH_REQUEST_PATTERN = "voting.return-codes.CreateLVCCShareHashRequest.";
	public static final String CREATE_LVCC_SHARE_HASH_RESPONSE_PATTERN = "voting.return-codes.CreateLVCCShareHashResponse.";

	public static final String VERIFY_LVCC_SHARE_HASH_REQUEST_PATTERN = "voting.return-codes.VerifyLVCCShareHashRequest.";
	public static final String VERIFY_LVCC_SHARE_HASH_RESPONSE_PATTERN = "voting.return-codes.VerifyLVCCShareHashResponse.";
	public static final String MIX_DEC_ONLINE_REQUEST_PATTERN = "tally.mixing.MixDecOnlineRequest.";
	public static final String MIX_DEC_ONLINE_RESPONSE_PATTERN = "tally.mixing.MixDecOnlineResponse.";
	public static final String VOTING_SERVER = "voting-server";
	public static final String CONTROL_COMPONENT = "control-component.";

	private SharedQueue() {
		// static usage only.
	}

	public static String fromName(final String name) {
		return switch (name) {
			case "MIX_DEC_ONLINE_RESPONSE_PATTERN" -> MIX_DEC_ONLINE_RESPONSE_PATTERN;
			case "CREATE_LVCC_SHARE_HASH_RESPONSE_PATTERN" -> CREATE_LVCC_SHARE_HASH_RESPONSE_PATTERN;
			case "VERIFY_LVCC_SHARE_HASH_RESPONSE_PATTERN" -> VERIFY_LVCC_SHARE_HASH_RESPONSE_PATTERN;
			default -> throw new IllegalArgumentException(String.format("Unknown shared queue name provided. [provided name: %s]", name));
		};
	}
}
