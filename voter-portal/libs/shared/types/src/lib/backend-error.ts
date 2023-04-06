/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
import { ErrorMessage } from './error-message';

type OvApiNumberOfAttemptsError = {
  numberOfRemainingAttempts: number;
};

type OvApiShortValidationError = {
  validationErrorMsg: string;
}

type OvApiValidationError = {
  validationError: { validationErrorType: string; errorArgs?: string[] };
  httpStatus: number;
};

type OvHttpStatusError = {
  httpStatus: number;
};

export class BackendError extends Error {
  validationErrorMsg: string = ErrorMessage.ERROR;
  numberOfRemainingAttempts?: number;

  constructor(error?: unknown) {
    super(`Backend Error: ${error}`);

    if (typeof error === 'number') {
      this.parseNumberError(error);
    }

    if (error && typeof error === 'object') {
      if ('numberOfRemainingAttempts' in error) {
        this.numberOfRemainingAttempts = (error as OvApiNumberOfAttemptsError).numberOfRemainingAttempts;
        this.validationErrorMsg = ErrorMessage.IDENTIFICATION_INVALID;
      }

      if ('validationErrorMsg' in error) {
        this.validationErrorMsg = (error as OvApiShortValidationError).validationErrorMsg;
      }

      if ('validationError' in error) {
        this.parseValidationError(error as OvApiValidationError);
      } else if ('httpStatus' in error && [401, 412, 422].includes((error as OvHttpStatusError).httpStatus)) {
        this.validationErrorMsg = ErrorMessage.SESSION_EXPIRED;
      }
    }
  }

  private parseNumberError(error: number): void {
    switch (error) {
      case 0:
        this.validationErrorMsg = ErrorMessage.CONNECTION_ERROR;
        break;
      case 401:
        this.validationErrorMsg = ErrorMessage.IDENTIFICATION_INVALID;
        break;
      case 403:
        this.validationErrorMsg = ErrorMessage.AUTHENTICATION_BLOCKED;
        break;
      case 404:
        this.validationErrorMsg = ErrorMessage.INITIALIZATION_CODE_INVALID;
    }
  }

  private parseValidationError(error: OvApiValidationError): void {
    const { validationErrorType, errorArgs } = error.validationError;

    this.validationErrorMsg = errorArgs && errorArgs[0] === ErrorMessage.BLOCKED
      ? ErrorMessage.BLOCKED
      : validationErrorType;

    if (this.validationErrorMsg === ErrorMessage.BALLOT_CASTING_KEY_INVALID && errorArgs?.length) {
      this.numberOfRemainingAttempts = parseInt(errorArgs[0]);
    }
  }
}
