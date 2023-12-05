/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */
/* global require */

import { GqElement } from "crypto-primitives-ts/lib/esm/math/gq_element";
import { SessionService } from "../../../services/session.service";
import { VotingServerService } from "../../../services/voting-server.service";
import { createConfirmMessage } from "./create-confirm-message.algorithm";
import { VoterPortalInputError } from "../../../services/voter-portal-input-error";
import { AuthenticationChallenge } from "../authenticate-voter/get-authentication-challenge.types";
import { getAuthenticationChallenge } from "../authenticate-voter/get-authentication-challenge.algorithm";
import { validateBallotCastingKey, validateUUID } from "../../../services/format-validator";
import { serializeGqGroup, serializeGroupElement } from "../../../services/primitives-serializer";
import { ConfirmVoteRequestPayload, ConfirmVoteResponse, ConfirmVoteResponsePayload } from "./confirm-vote.types";
import { CHARACTER_LENGTH_OF_BALLOT_CASTING_KEY, CONFIRMATION_KEY_INCORRECT_ERROR_CODE } from "../../voter-authentication/constants";

export class ConfirmVotePhase {
  private sessionService: SessionService;
  private votingServerService: VotingServerService;

  constructor() {
    this.sessionService = SessionService.getInstance();
    this.votingServerService = new VotingServerService();
  }

  /**
   * Implements the confirmVote phase of the protocol.
   *
   * @param {string} ballotCastingKey - the voter ballot casting key.
   *
   * @returns {Promise<ConfirmVoteResponse>} - the confirmVote response expected by the Voter-Portal.
   */
  public async confirmVote(ballotCastingKey: string): Promise<ConfirmVoteResponse> {

    this.validateBallotCastingKeyInput(ballotCastingKey);

    const primitivesParams = this.sessionService.primitivesParams();
    const voterAuthenticationData = this.sessionService.voterAuthenticationData();

    // Call CreateConfirmMessage algorithm
    const confirmationKey: GqElement = createConfirmMessage(
      {
        encryptionGroup: primitivesParams.encryptionGroup,
        electionEventId: validateUUID(voterAuthenticationData.electionEventId),
        characterLengthOfTheBallotCastingKey: CHARACTER_LENGTH_OF_BALLOT_CASTING_KEY
      },
      ballotCastingKey,
      this.sessionService.verificationCardSecretKey()
    );

    // Call GetAuthenticationChallenge algorithm
    const authenticationChallenge: AuthenticationChallenge = await getAuthenticationChallenge(
      {
        electionEventId: voterAuthenticationData.electionEventId,
        authenticationStep: "confirmVote"
      },
      this.sessionService.startVotingKey(),
      this.sessionService.extendedAuthenticationFactor()
    );

    // Prepare and post payload to the Voting Server
    const confirmVoteRequestPayload: ConfirmVoteRequestPayload = {
      contextIds: {
        electionEventId: voterAuthenticationData.electionEventId,
        verificationCardSetId: voterAuthenticationData.verificationCardSetId,
        verificationCardId: voterAuthenticationData.verificationCardId
      },
      authenticationChallenge: authenticationChallenge,
      confirmationKey: serializeGroupElement(confirmationKey),
      encryptionGroup: JSON.parse(serializeGqGroup(primitivesParams.encryptionGroup))
    };
    const confirmVoteResponsePayload: ConfirmVoteResponsePayload = await this.votingServerService.confirmVote(confirmVoteRequestPayload);

    return {
      voteCastReturnCode: confirmVoteResponsePayload.shortVoteCastReturnCode
    };
  }

  /**
   * Throws a Voter Portal input error if the ballot casting key is not valid.
   * @param {string} ballotCastingKey - the voter ballot casting key.
   */
  private validateBallotCastingKeyInput(ballotCastingKey: string) {
    try {
      validateBallotCastingKey(ballotCastingKey);
    } catch (_error) {
      throw new VoterPortalInputError(CONFIRMATION_KEY_INCORRECT_ERROR_CODE, _error.message);
    }
  }

}
