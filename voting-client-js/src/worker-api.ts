/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import { SendVote } from "./voting-phase/send-vote/send-vote";
import { ConfirmVote } from "./voting-phase/confirm-vote/confirm-vote";
import { translateBallot } from "./model/ballot-parser";
import { SendVoteResponse } from "./voting-phase/send-vote/send-vote.types";
import { AuthenticateVoter } from "./voting-phase/authenticate-voter/authenticate-voter";
import { ConfirmVoteResponse } from "./voting-phase/confirm-vote/confirm-vote.types";
import { AuthenticateVoterResponse } from "./voting-phase/authenticate-voter/authenticate-voter.types";

/**
 * Provides an api for the worker calls.
 */
class WorkerApi {
  public static authenticateVoter(startVotingKey: string, extendedAuthenticationFactor: string, electionEventId: string, lang: string): Promise<AuthenticateVoterResponse> {
    const authenticateVoter: AuthenticateVoter = new AuthenticateVoter();
    return authenticateVoter.authenticateVoterPhase(startVotingKey, extendedAuthenticationFactor, electionEventId, lang);
  }

  public static sendVote(selectedVotingOptions: string[], voterWriteIns: string[]): Promise<SendVoteResponse> {
    const sendVote: SendVote = new SendVote();
    return sendVote.sendVotePhase(selectedVotingOptions, voterWriteIns);
  }

  public static confirmVote(ballotCastingKey: string): Promise<ConfirmVoteResponse> {
    const confirmVote: ConfirmVote = new ConfirmVote();
    return confirmVote.confirmVotePhase(ballotCastingKey);
  }

  public static translateBallot(ballot: any, lang: string) {
    return translateBallot(ballot, lang);
  }
}
/**
 * @typedef {object} WorkerRequestPayload.
 * @property {string} operation, the operation to invoke.
 * @property {Array} args, arguments for the invoked operation.
 */

/**
 * @typedef {object} MessageEvent.
 * @property {WorkerRequestPayload} data, the request from the api.
 */

/**
 * Handles a request from the api.
 * @param {MessageEvent} workerMessage - the message received from the worker.
 * @returns {Promise<unknown>} - operation response.
 */
self.onmessage = function handleRequestFromApi(workerMessage: MessageEvent): void {
  const { operation, args } = workerMessage.data;
  let response;
  try {
    response = WorkerApi[operation].apply(WorkerApi, Array.isArray(args) ? args : [args]);
  } catch (error) {
    throw new Error(`Error calling the Worker API. [operation: "${operation}, error:${error}]`);
  }

  // Handling only the result and error (no progress or pending).
  response.then(
    (promiseResult) => {
      self.postMessage({
        operation: operation,
        result: promiseResult
      });
    },
    (promiseError) => {
      self.postMessage({
        operation: operation,
        error: promiseError.errorResponse
      });
    }
  );
};
