/*
 * (c) Copyright 2023 Swiss Post Ltd.
 */

import { getKey } from "../../../../src/protocol/voting-phase/authenticate-voter/get-key.algorithm";
import { ZqElement } from "crypto-primitives-ts/lib/esm/math/zq_element";
import { PrimitivesParams } from "../../../../src/services/primitives-params.types";
import { parsePrimitivesParams } from "../../../../src/services/primitives-params-parser";
import { ParsedVerificationCard } from "../../../../src/protocol/voting-phase/authenticate-voter/authenticate-voter.types";

import authenticateVoterResponseJson from "../../../tools/data/authenticate-voter-response.json";

describe("Get key algorithm", function() {

  it("should return a private key", async function() {
    const parsedVerificationCard: ParsedVerificationCard = JSON.parse(authenticateVoterResponseJson.verificationCard);
    const primitivesParams: PrimitivesParams = parsePrimitivesParams(
      authenticateVoterResponseJson.votingClientPublicKeys,
      parsedVerificationCard,
      authenticateVoterResponseJson.primesMappingTable
    );

    const key: ZqElement = await getKey(
      {
        encryptionGroup: primitivesParams.encryptionGroup,
        electionEventId: authenticateVoterResponseJson.voterAuthenticationData.electionEventId,
        verificationCardSetId: authenticateVoterResponseJson.voterAuthenticationData.verificationCardSetId,
        electionPublicKey: primitivesParams.electionPublicKey,
        choiceReturnCodesEncryptionPublicKey: primitivesParams.choiceReturnCodesEncryptionPublicKey,
        primesMappingTable: primitivesParams.primesMappingTable,
        characterLengthOfTheStartVotingKey: 24
      },
      "ptbni9gqn4kz2yk5s429rrmt",
      parsedVerificationCard.verificationCardKeystore,
      parsedVerificationCard.id
    );

    expect(null).not.toBe(key);
  }, 30000);

});


