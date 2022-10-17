/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.tally;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

import java.math.BigInteger;

import org.bouncycastle.pqc.math.linearalgebra.IntegerFunctions;
import org.springframework.stereotype.Service;

import ch.post.it.evoting.cryptoprimitives.math.GqElement;
import ch.post.it.evoting.cryptoprimitives.math.GqGroup;
import ch.post.it.evoting.cryptoprimitives.math.ZqElement;
import ch.post.it.evoting.cryptoprimitives.math.ZqGroup;

/**
 * Implements the QuadraticResidueToWriteIn algorithm.
 */
@Service
public class QuadraticResidueToWriteInAlgorithm {

	private final IntegerToWriteInAlgorithm integerToWriteInAlgorithm;

	public QuadraticResidueToWriteInAlgorithm(final IntegerToWriteInAlgorithm integerToWriteInAlgorithm) {
		this.integerToWriteInAlgorithm = integerToWriteInAlgorithm;
	}

	/**
	 * Maps a quadratic residue to a write-in string.
	 *
	 * @param encryptionGroup  the encryption group. Must be non-null.
	 * @param quadraticResidue y, the quadratic residue as a {@link GqElement}. Must be non-null.
	 * @return the corresponding write-in string.
	 * @throws NullPointerException     if any parameter is null.
	 * @throws IllegalArgumentException if the group of the quadratic residue is not equal to the encryption group.
	 */
	public String quadraticResidueToWriteIn(final GqGroup encryptionGroup, final GqElement quadraticResidue) {
		checkNotNull(encryptionGroup);

		// Input.
		final GqElement y = checkNotNull(quadraticResidue);

		// Cross-group check.
		checkArgument(y.getGroup().equals(encryptionGroup), "The quadratic residue group must be equal to the encryption group.");

		// Operation.
		final ZqElement x = sqrtAndMod(encryptionGroup, y);

		return integerToWriteInAlgorithm.integerToWriteIn(encryptionGroup, x);
	}

	/**
	 * @return the square root mod p of {@code y} in {@link ZqGroup} of same order as {@code encryptionGroup}.
	 */
	private ZqElement sqrtAndMod(final GqGroup encryptionGroup, final GqElement y) {
		final ZqGroup zqGroup = ZqGroup.sameOrderAs(encryptionGroup);
		final BigInteger p = encryptionGroup.getP();

		// Computes sqrt(y) mod p
		final BigInteger x = IntegerFunctions.ressol(y.getValue(), p);

		// Takes the result in zqGroup
		final BigInteger xInZqGroup = zqGroup.isGroupMember(x) ? x : p.subtract(x);

		return ZqElement.create(xInZqGroup, zqGroup);
	}
}
