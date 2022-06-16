/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.voting.confirmvote;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigInteger;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import ch.post.it.evoting.cryptoprimitives.domain.ControlComponentConstants;
import ch.post.it.evoting.cryptoprimitives.domain.returncodes.SignedPayload;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableBigInteger;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;
import ch.post.it.evoting.domain.ContextIds;

@JsonPropertyOrder({ "contextIds", "nodeId", "hashLongVoteCastCodeShare", "requestId", "signature" })
public class ControlComponenthlVCCPayload implements SignedPayload {
	@JsonProperty
	private final ContextIds contextIds;

	@JsonProperty
	private final Integer nodeId;

	@JsonProperty
	private final String hashLongVoteCastCodeShare;

	@JsonProperty
	private final String requestId;

	@JsonProperty
	private CryptoPrimitivesSignature signature;

	@JsonCreator
	public ControlComponenthlVCCPayload(
			@JsonProperty("contextIds")
			final ContextIds contextIds,
			@JsonProperty("nodeId")
			final Integer nodeId,
			@JsonProperty("hashLongVoteCastCodeShare")
			final String hashLongVoteCastCodeShare,
			@JsonProperty("requestId")
			final String requestId,
			@JsonProperty("signature")
			final CryptoPrimitivesSignature signature) {
		this.contextIds = checkNotNull(contextIds);
		this.nodeId = checkNotNull(nodeId);
		this.hashLongVoteCastCodeShare = checkNotNull(hashLongVoteCastCodeShare);
		this.requestId = checkNotNull(requestId);
		this.signature = checkNotNull(signature);

		checkArgument(ControlComponentConstants.NODE_IDS.contains(nodeId), "Node ID must be in the range 1 to 4");
		checkArgument(isStringBase64Encoded(hashLongVoteCastCodeShare),
				String.format("The hashLongVoteCastCodeShare (%s) must be in format Base64 ", hashLongVoteCastCodeShare));
	}

	/**
	 * Checks that a string value is in format Base64.
	 * <p>
	 * A regular expression that validates base64 encoded data needs to check for the characters A to Z, a to z, 0 to 9, plus (+), and forward-slash
	 * (/) combined in a multiple of 4. If the number of characters is not an exact multiple of 4, the expression must search for the equal sign (=)
	 * as padding at the end.
	 * <p>
	 * Regex:  ^(?:[A-Za-z\d+/]{4})*(?:[A-Za-z\d+/]{3}=|[A-Za-z\d+/]{2}==)?$
	 *
	 * @param toValidate The value to be validated
	 * @return true if the value is in format Base64
	 */
	private boolean isStringBase64Encoded(String toValidate) {
		final String base64Regex = "^(?:[A-Za-z\\d+/]{4})*(?:[A-Za-z\\d+/]{3}=|[A-Za-z\\d+/]{2}==)?$";
		try {
			final Pattern pattern = Pattern.compile(base64Regex);

			return pattern.matcher(toValidate).matches();
		} catch (final Exception ex) {
			return false;
		}
	}

	public ControlComponenthlVCCPayload(final ContextIds contextIds, final Integer nodeId, final String hashLongVoteCastCodeShare,
			final String requestId) {
		this.contextIds = checkNotNull(contextIds);
		this.nodeId = checkNotNull(nodeId);
		this.hashLongVoteCastCodeShare = checkNotNull(hashLongVoteCastCodeShare);
		this.requestId = requestId;
	}

	public ContextIds getContextIds() {
		return contextIds;
	}

	public String getHashLongVoteCastCodeShare() {
		return hashLongVoteCastCodeShare;
	}

	public Integer getNodeId() {
		return nodeId;
	}

	public String getRequestId() {
		return requestId;
	}

	@Override
	public boolean equals(final Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final ControlComponenthlVCCPayload that = (ControlComponenthlVCCPayload) o;
		return contextIds.equals(that.contextIds) &&
				nodeId.equals(that.nodeId) &&
				hashLongVoteCastCodeShare.equals(that.hashLongVoteCastCodeShare) &&
				requestId.equals(that.requestId);
	}

	@Override
	public int hashCode() {
		return Objects.hash(contextIds, nodeId, hashLongVoteCastCodeShare, requestId);
	}

	@Override
	public CryptoPrimitivesSignature getSignature() {
		return this.signature;
	}

	@Override
	public void setSignature(CryptoPrimitivesSignature signature) {
		this.signature = checkNotNull(signature);

	}

	@Override
	public List<? extends Hashable> toHashableForm() {
		return List.of(contextIds,
				HashableBigInteger.from(BigInteger.valueOf(nodeId)),
				HashableString.from(hashLongVoteCastCodeShare),
				HashableString.from(requestId));
	}
}
