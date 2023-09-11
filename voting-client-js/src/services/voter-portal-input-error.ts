/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

export class VoterPortalInputError extends Error {
  private errorResponse: object;

  constructor(status: string) {
    super("Voter Portal input error.");
    this.errorResponse = { errorStatus: status };
    // Set the prototype explicitly.
    Object.setPrototypeOf(this, VoterPortalInputError.prototype);
  }
}