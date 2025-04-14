/*
 * (c) Copyright 2025 Swiss Post Ltd.
 */
package ch.post.it.evoting.controlcomponent.protocol.preliminaries.extractedelectionevent;

import static com.google.common.base.Preconditions.checkNotNull;

import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.hashing.Hash;
import ch.post.it.evoting.cryptoprimitives.math.Base64;
import ch.post.it.evoting.domain.preliminaries.extractedelectionevent.ExtractedElectionEvent;
import ch.post.it.evoting.domain.preliminaries.extractedelectionevent.ExtractedVerificationCardSet;

/**
 * Implements the GetHashExtractedElectionEvent algorithm.
 */
@Service
public class GetHashExtractedElectionEventAlgorithm {

	private final Base64 base64;
	private final Hash hash;

	public GetHashExtractedElectionEventAlgorithm(final Base64 base64, final Hash hash) {
		this.base64 = base64;
		this.hash = hash;
	}

	/**
	 * Gets the hash of the extracted election event.
	 * <p>
	 * Recursively hashes the extracted election event and then base64 encodes the result.
	 * </p>
	 *
	 * @param extractedElectionEvent eee, the {@link ExtractedElectionEvent}. Must be non-null. Contains the following:
	 *                               <ul>
	 *                                   <li>hContext, the hash election event context.</li>
	 *                                   <li>(p, q, g), the encryption group.</li>
	 *                                   <li>ee, the election event id.</li>
	 *                                   <li>(pk<sub>CCR_1</sub>, pk<sub>CCR_2</sub>, pk<sub>CCR_3</sub>, pk<sub>CCR_4</sub>), the CCR's Choice Return Codes encryption public keys.</li>
	 *                                   <li>The list of extracted verification card sets. Each {@link ExtractedVerificationCardSet} contains the following:
	 *                                   <ul>
	 *                                       <li>vcs, the verification card set id.</li>
	 *                                       <li>h, the hash context.</li>
	 *                                       <li>&psi;, the number of selections.</li>
	 *                                       <li>&delta;, the number of write-ins + 1.</li>
	 *                                       <li>L<sub>lVCC</sub>, the long Vote Cast Return Codes allow list.</li>
	 *                                    </ul>
	 *                                </ul>
	 * @return {@code d}, the hash extracted election event encoded in Base64.
	 * @throws NullPointerException if the extracted election event is {@code null}.
	 */
	@SuppressWarnings("java:S117")
	public String getHashExtractedElectionEvent(final ExtractedElectionEvent extractedElectionEvent) {
		checkNotNull(extractedElectionEvent);

		// Operation.

		// The ExtractedElectionEvent method toHashableForm recursively hashes the extracted election event as specified.
		// The recursiveHash method calls the ExtractedElectionEvent's toHashableForm, which then invokes the ExtractedVerificationCardSet's toHashableForm.
		// This transforms the extracted verification card set into a hashable list.
		// This approach ensures a type-safe, object-oriented implementation of the algorithm that adheres to the specification.
		return base64.base64Encode(hash.recursiveHash(extractedElectionEvent));
	}
}
