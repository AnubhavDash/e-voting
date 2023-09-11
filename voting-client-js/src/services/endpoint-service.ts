/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

export class EndpointService {
  private static readonly host: string = "/vs-ws-rest/api/v1/processor/voting";

  /**
   * Provides the 'authenticateVoter' rest url.
   * @param {string} electionEventId - the election event id.
   * @param {string} credentialId - the credential id.
   * @returns {string} - the 'authenticateVoter' url.
   */
  public authenticateVoterUrl(electionEventId: string, credentialId: string): string {
    const url: string = `authenticatevoter/electionevent/${electionEventId}/credentialId/${credentialId}/authenticate`;
    return `${EndpointService.host}/${url}`;
  }

  /**
   * Provides the 'sendVote' rest url.
   * @param {string} electionEventId - the election event id.
   * @param {string} verificationCardSetId - the verification card set id.
   * @param {string} credentialId - the credential id.
   * @param {string} verificationCardId - the verification card id.
   * @returns {string} - the 'sendVote' url.
   */
  public sendVoteUrl(electionEventId: string, verificationCardSetId: string, credentialId: string, verificationCardId: string): string {
    const url: string = `sendvote/electionevent/${electionEventId}/verificationcardset/${verificationCardSetId}/credentialId/${credentialId}/verificationcard/${verificationCardId}`;
    return `${EndpointService.host}/${url}`;
  }

  /**
   * Provides the 'confirmVote' rest url.
   * @param {string} electionEventId - the election event id.
   * @param {string} verificationCardSetId - the verification card set id.
   * @param {string} credentialId - the credential id.
   * @param {string} verificationCardId - the verification card id.
   * @returns {string} - the 'confirmVote' url.
   */
  public confirmVoteUrl(electionEventId: string, verificationCardSetId: string, credentialId: string, verificationCardId: string): string {
    const url: string = `confirmvote/electionevent/${electionEventId}/verificationcardset/${verificationCardSetId}/credentialId/${credentialId}/verificationcard/${verificationCardId}`;
    return `${EndpointService.host}/${url}`;
  }
}