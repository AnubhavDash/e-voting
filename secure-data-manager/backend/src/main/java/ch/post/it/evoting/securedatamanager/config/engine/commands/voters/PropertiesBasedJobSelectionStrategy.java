/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.config.engine.commands.voters;

import org.springframework.stereotype.Component;

import ch.post.it.evoting.securedatamanager.commons.Constants;

@Component
public class PropertiesBasedJobSelectionStrategy {

	private static final String PREFIX = Constants.VOTING_CARD_SET_GENERATION;

	public String select() {
		return PREFIX;
	}
}