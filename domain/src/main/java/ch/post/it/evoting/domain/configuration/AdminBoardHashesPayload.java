/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.domain.configuration;

import static ch.post.it.evoting.cryptoprimitives.domain.validations.Validations.validateUUID;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.util.Base64;
import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import ch.post.it.evoting.cryptoprimitives.domain.returncodes.SignedPayload;
import ch.post.it.evoting.cryptoprimitives.domain.signature.CryptoPrimitivesSignature;
import ch.post.it.evoting.cryptoprimitives.domain.validations.Validations;
import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;

@JsonPropertyOrder({ "electionEventId", "adminBoardHashes", "signature" })
public class AdminBoardHashesPayload implements SignedPayload {

	private final String electionEventId;

	private final List<String> adminBoardHashes;

	private final int threshold;

	private CryptoPrimitivesSignature signature;

	@JsonCreator
	public AdminBoardHashesPayload(
			@JsonProperty("electionEventId")
			final String electionEventId,
			@JsonProperty("adminBoardHashes")
			final List<String> adminBoardHashes,
			@JsonProperty("threshold")
			final int threshold,
			@JsonProperty("signature")
			final CryptoPrimitivesSignature signature
	) {
		this.electionEventId = validateUUID(electionEventId);
		this.adminBoardHashes = List.copyOf(checkNotNull(adminBoardHashes));
		checkArgument(this.adminBoardHashes.size() >= 2);
		this.adminBoardHashes.forEach(Validations::validateBase64Encoded);
		this.threshold = threshold;
		this.signature = checkNotNull(signature);
	}

	public AdminBoardHashesPayload(final String electionEventId, final List<byte[]> adminBoardHashes, final int threshold) {
		this.electionEventId = validateUUID(electionEventId);
		final List<byte[]> adminBoardHashesCopy = List.copyOf(checkNotNull(adminBoardHashes));
		checkArgument(adminBoardHashesCopy.size() >= 2);
		this.adminBoardHashes = adminBoardHashesCopy.stream().parallel()
				.map(byte[]::clone)
				.map(hash -> Base64.getEncoder().encodeToString(hash))
				.toList();
		this.threshold = threshold;
	}

	public String getElectionEventId() {
		return electionEventId;
	}

	public List<byte[]> getAdminBoardHashes() {
		return List.copyOf(adminBoardHashes.stream()
				.map(hash -> Base64.getDecoder().decode(hash))
				.toList());
	}

	public int getThreshold() {
		return threshold;
	}

	public CryptoPrimitivesSignature getSignature() {
		return signature;
	}

	public void setSignature(final CryptoPrimitivesSignature signature) {
		this.signature = checkNotNull(signature);
	}

	@Override
	public List<Hashable> toHashableForm() {
		return List.of(
				HashableString.from(electionEventId),
				HashableList.from(adminBoardHashes.stream().map(HashableString::from).toList()),
				HashableString.from(String.valueOf(threshold)));
	}

	@Override
	public boolean equals(final Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}
		final AdminBoardHashesPayload that = (AdminBoardHashesPayload) o;
		return electionEventId.equals(that.electionEventId) &&
				adminBoardHashes.equals(that.adminBoardHashes) &&
				threshold == that.threshold &&
				Objects.equals(signature, that.signature);
	}

	@Override
	public int hashCode() {
		return Objects.hash(electionEventId, adminBoardHashes, threshold, signature);
	}
}
