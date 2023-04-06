/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
import { BackendError } from './backend-error';
import { ErrorMessage } from './error-message';

describe('BackendError', () => {
  // eslint-disable-next-line @typescript-eslint/no-empty-function
  jest.spyOn(console, 'error').mockImplementation(() => {});

  describe('number-errors', () => {
    it('should create correct mesage for 0', () => {
      const error = new BackendError(0);
      expect(error.validationErrorMsg).toBe(ErrorMessage.CONNECTION_ERROR);
    });
    it('should create correct mesage for 401', () => {
      const error = new BackendError(401);
      expect(error.validationErrorMsg).toBe(ErrorMessage.IDENTIFICATION_INVALID);
    });
    it('should create correct mesage for 403', () => {
      const error = new BackendError(403);
      expect(error.validationErrorMsg).toBe(ErrorMessage.AUTHENTICATION_BLOCKED);
    });
    it('should create correct mesage for 404', () => {
      const error = new BackendError(404);
      expect(error.validationErrorMsg).toBe(ErrorMessage.INITIALIZATION_CODE_INVALID);
    });
  });

  describe('OvApiValidationError', () => {
    it('should create corret message for OvApiValidationError, BLOCKED', () => {
      const error = new BackendError({
        validationError: { errorArgs: ['BLOCKED'] },
      });
      expect(error.validationErrorMsg).toBe(ErrorMessage.BLOCKED);
    });

    it('should create corret message for OvApiValidationError, SESSION_EXPIRED', () => {
      const error = new BackendError({
        validationError: { validationErrorType: 'SESSION_EXPIRED' },
      });
      expect(error.validationErrorMsg).toBe(ErrorMessage.SESSION_EXPIRED);
    });

    it('should create corret message for OvApiValidationError, BALLOT_CASTING_KEY_INCORRECT', () => {
      const error = new BackendError({
        validationError: {
          validationErrorType: 'BALLOT_CASTING_KEY_INCORRECT',
        },
      });
      expect(error.validationErrorMsg).toBe(
        ErrorMessage.BALLOT_CASTING_KEY_INCORRECT,
      );
    });

    it('should create corret message for OvApiValidationError, BALLOT_CASTING_BLOCKED', () => {
      const error = new BackendError({
        validationError: { validationErrorType: 'BALLOT_CASTING_BLOCKED' },
      });
      expect(error.validationErrorMsg).toBe(ErrorMessage.BALLOT_CASTING_BLOCKED);
    });

    it('should create corret message for OvApiValidationError, BALLOT_CASTING_KEY_INVALID', () => {
      const error = new BackendError({
        validationError: {
          validationErrorType: 'BALLOT_CASTING_KEY_INVALID',
          errorArgs: [ 10 ],
        },
      });
      expect(error.validationErrorMsg).toBe(
        ErrorMessage.BALLOT_CASTING_KEY_INVALID,
      );
      expect(error.numberOfRemainingAttempts).toBe(10);
    });
  });

  describe('OvApiNumberOfAttemptsError, OvApiShortValidationError and httpStatus', () => {
    it('should create corret message for OvApiNumberOfAttemptsError', () => {
      const error = new BackendError({ numberOfRemainingAttempts: 3 });
      expect(error.numberOfRemainingAttempts).toBe(3);
      expect(error.validationErrorMsg).toBe(ErrorMessage.IDENTIFICATION_INVALID);
    });

    it('should create corret message for OvApiShortValidationError', () => {
      const error = new BackendError({ validationErrorMsg: 'TEST' });
      expect(error.validationErrorMsg).toBe('TEST');
    });

    it('should create message SESSION_EXPIRED for httpStatus 401, 412 and 433', () => {
      [ 401, 412, 422 ].forEach((httpStatus) => {
        const error = new BackendError({ httpStatus: httpStatus });
        expect(error.validationErrorMsg).toBe(ErrorMessage.SESSION_EXPIRED);
      });
    });

    it('should create default message ERROR for unknown httpStatus', () => {
      const error = new BackendError({ httpStatus: 123 });
      expect(error.validationErrorMsg).toBe(ErrorMessage.ERROR);
    });
  });
});
