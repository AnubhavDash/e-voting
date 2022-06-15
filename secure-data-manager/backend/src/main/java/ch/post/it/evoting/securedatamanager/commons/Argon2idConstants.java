/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.commons;

public final class Argon2idConstants {

	public static final int SALT_LENGTH = 16;  		// default in Argon2PasswordEncoder

	public static final int HASH_LENGTH = 32;  		// default in Argon2PasswordEncoder

	public static final int PARALLELISM = 8;

	public static final int MEMORY = 1 << 21;

	public static final int ITERATIONS = 2;

	private Argon2idConstants() {
	}

}
