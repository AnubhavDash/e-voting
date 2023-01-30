/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.commons.ui.ws.rs.exceptions;

/**
 * Contains all the exception messages.
 */
public final class ApplicationExceptionMessages {

	/**
	 * The name of the exception message in case of a query parameter is null.
	 */
	public static final String EXCEPTION_MESSAGE_QUERY_PARAMETER_IS_NULL = "Query parameter can not be null!";

	/**
	 * The name of the exception message in case of a query parameter is null or invalid.
	 */
	public static final String EXCEPTION_MESSAGE_QUERY_PARAMETER_IS_NULL_OR_INVALID = "Query parameter is null or invalid!";

	/**
	 * The name of the exception message in case of a query parameter does not correspond to the received payload.
	 */
	public static final String EXCEPTION_MESSAGE_QUERY_PARAMETER_NOT_MATCH_PAYLOAD = "Query parameter does not correspond to the payload!";

	/*
	 * Avoid instantiation.
	 */

	/**
	 * Instantiates a new application exception messages.
	 */
	private ApplicationExceptionMessages() {
	}
}
