/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.shared.process;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import ch.post.it.evoting.cryptoprimitives.collection.ImmutableByteArray;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2Factory;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2Profile;

class BoardPasswordHashServiceTest {

	private static final char[] BOARD_PASSWORD_1 = "Password_LongBoardPassword1".toCharArray();
	private static final char[] BOARD_PASSWORD_2 = "Password_LongBoardPassword2".toCharArray();
	private static final List<char[]> BOARD_PASSWORDS = List.of(BOARD_PASSWORD_1, BOARD_PASSWORD_2);

	private static BoardPasswordHashService boardPasswordHashService;

	@BeforeAll
	static void setUpAll() {
		final Argon2Profile profile = Argon2Profile.TEST;
		final Argon2 argon2 = Argon2Factory.createArgon2(profile);
		boardPasswordHashService = new BoardPasswordHashService(argon2);
	}

	@Test
	void cyclicTest() {
		final List<ImmutableByteArray> hashes = assertDoesNotThrow(() -> boardPasswordHashService.hashPasswords(BOARD_PASSWORDS));
		assertAll(
				() -> assertTrue(boardPasswordHashService.verifyPassword(BOARD_PASSWORD_1, hashes.getFirst())),
				() -> assertTrue(boardPasswordHashService.verifyPassword(BOARD_PASSWORD_2, hashes.get(1)))
		);
	}

	@Nested
	class HashPasswords {
		@Test
		void hashPasswordsHappyPath() {
			final List<ImmutableByteArray> hashes = assertDoesNotThrow(() -> boardPasswordHashService.hashPasswords(BOARD_PASSWORDS));
			assertEquals(2, hashes.size());
		}

		@Test
		void hashPasswordsNullPasswordsThrows() {
			assertThrows(NullPointerException.class, () -> boardPasswordHashService.hashPasswords(null));
		}
	}

	@Nested
	class VerifyPassword {
		private final List<ImmutableByteArray> hashes = boardPasswordHashService.hashPasswords(BOARD_PASSWORDS);

		@Test
		void verifyPasswordHappyPath() {
			assertAll(
					() -> assertTrue(
							boardPasswordHashService.verifyPassword(BOARD_PASSWORD_1, hashes.getFirst())),
					() -> assertTrue(
							boardPasswordHashService.verifyPassword(BOARD_PASSWORD_2, hashes.get(1)))
			);
		}

		@Test
		void verifyPasswordNullBoardMemberHashThrows() {
			assertThrows(NullPointerException.class, () -> boardPasswordHashService.verifyPassword(BOARD_PASSWORD_1, null));
		}

		@Test
		void verifyPasswordInvalidBoardMemberHashThrows() {
			final char[] invalidPassword = "invalid".toCharArray();
			final ImmutableByteArray passwordHash = hashes.getFirst();
			assertFalse(boardPasswordHashService.verifyPassword(invalidPassword, passwordHash));
		}
	}

}
