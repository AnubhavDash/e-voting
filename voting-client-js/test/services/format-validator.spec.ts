/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import { FailedValidationError } from "../../src/services/failed-validation-error";
import { ParsedVerificationCard } from "../../src/protocol/voting-phase/authenticate-voter/authenticate-voter.types";
import {
  validateActualVotingOptions,
  validateBase32StringWithoutPadding,
  validateBase64String,
  validateUUID
} from "../../src/services/format-validator";

import authenticateVoterResponseJson from "../tools/data/authenticate-voter-response.json";

describe("Validations methods", function(): void {

  test("validateUUID should validate and return a UUID", async function(): Promise<void> {
    expect(() => validateUUID(authenticateVoterResponseJson.voterAuthenticationData.electionEventId)).not.toThrow();
  });

  test("validateBase32StringWithoutPadding should validate and return base32 string", async function(): Promise<void> {
    expect(() => validateBase32StringWithoutPadding("jwwjecjkixjo7r6mdfxcim7x", 24)).not.toThrow();
  });

  test("validateBase64String should validate and return a base64 string", async function(): Promise<void> {
    const parsedVerificationCard: ParsedVerificationCard = JSON.parse(authenticateVoterResponseJson.verificationCard);
    expect(() => validateBase64String(parsedVerificationCard.verificationCardKeystore)).not.toThrow();
  });


  test("should fail with invalid XML xs:token actual voting option", function(): void {
    const invalidXMLTokens: string[] = [
      "aposidvnbq13458zœ¶@¼←“þ“ ¢@]œ“→”@µ€ĸ@{þ",
      " spacestart",
      "space between",
      "spaceend ",
      "pk23]",
      "asdacà!32",
      " a p2o3m",
      "<xyz>"
    ];

    invalidXMLTokens.forEach(invalidXMLToken => {
      expect(() => validateActualVotingOptions([invalidXMLToken]))
        .toThrow(FailedValidationError);
    });
  });

  test("should accept actual voting option when valid XML xs:token", function(): void {
    const validXMLTokens: string[] = [
      "123-456",
      "abc123",
      "789xyz",
      "xyz",
      "a_token",
      "another-token",
      "another|token"
    ];

    validXMLTokens.forEach(validXMLToken => {
      expect(() => validateActualVotingOptions([validXMLToken]))
        .not.toThrow();
    });
  });

});