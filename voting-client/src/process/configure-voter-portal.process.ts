/*
 * (c) Copyright 2024 Swiss Post Ltd.
 */

import {validateUUID} from "../domain/validations/validations";
import {VotingServerService} from "./voting-server.service";
import {ConfigureVoterPortalResponsePayload} from "../domain/configure-voter-portal.types";
import {checkArgument} from "crypto-primitives-ts/lib/esm/validation/preconditions";

export class ConfigureVoterPortalProcess {

	private votingServerService: VotingServerService;

	constructor() {
		this.votingServerService = new VotingServerService();
	}

	/**
	 * @param {string} electionEventId - the election event id.
	 * @returns {Promise<{}>} - the configureVoterPortal response expected by the Voter-Portal.
	 */
	public async configureVoterPortal(electionEventId: string): Promise<{}> {
		validateUUID(electionEventId);

		const configureVoterPortalResponsePayload: ConfigureVoterPortalResponsePayload = await this.votingServerService.configureVoterPortal(electionEventId);
		const config = JSON.parse(atob(configureVoterPortalResponsePayload.config));

		checkArgument(electionEventId === configureVoterPortalResponsePayload.electionEventId,
			`The election event id in the response does not match the request. [expected: ${electionEventId}, received: ${configureVoterPortalResponsePayload.electionEventId}]`);

		// Prepare the config for the Voter Portal
		config.electionEventId = configureVoterPortalResponsePayload.electionEventId;
		config.header.logo = configureVoterPortalResponsePayload.logo;
		config.favicon = configureVoterPortalResponsePayload.favicon;

		return config;
	}

}
