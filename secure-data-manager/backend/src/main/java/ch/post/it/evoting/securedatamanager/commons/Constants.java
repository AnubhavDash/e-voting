/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.commons;

public final class Constants {

	// ////////////////////////////////////
	//
	// characters
	//
	// ////////////////////////////////////

	public static final String EMPTY = "";

	// ////////////////////////////////////
	//
	// file extensions
	//
	// ////////////////////////////////////

	public static final String CSV = ".csv";

	public static final String JSON = ".json";

	public static final String PEM = ".pem";

	public static final String SEPARATOR_BEFORE_CHUNK_ID = ".";

	public static final String SIGN = ".sign";

	// ////////////////////////////////////
	//
	// filenames
	//
	// ////////////////////////////////////

	public static final String CONFIG_FILE_NAME_BALLOT_JSON = "ballot.json";

	public static final String CONFIG_FILE_NAME_ELECTION_OPTION_REPRESENTATIONS = "electionOptionRepresentations.csv";

	public static final String CONFIG_FILE_NAME_ENCRYPTION_PARAMETERS_PAYLOAD_JSON = "encryptionParametersPayload.json";

	public static final String CONFIG_FILE_NAME_PLATFORM_ROOT_CA = "platformRootCA.pem";

	public static final String CONFIG_FILE_NAME_PREFIX_SETUP_COMPONENT_VERIFICATION_DATA_PAYLOAD = "setupComponentVerificationDataPayload.";

	public static final String CONFIG_FILE_NAME_SETUP_COMPONENT_TALLY_DATA_PAYLOAD = "setupComponentTallyDataPayload.json";
	public static final String CONFIG_FILE_NAME_VOTER_INITIAL_CODES_PAYLOAD = "voterInitialCodesPayload.json";
	public static final String CONFIG_FILE_NAME_VOTER_RETURN_CODES_PAYLOAD = "voterReturnCodesPayload.json";

	public static final String CONFIG_FILE_NAME_SETUP_COMPONENT_VERIFICATION_CARD_KEYSTORES_PAYLOAD = "setupComponentVerificationCardKeystoresPayload.json";

	public static final String CONFIG_FILE_NAME_VERIFICATION_CARD_SECRET_KEY_PAYLOAD = "verificationCardSecretKeyPayload.json";

	public static final String CONFIG_FILE_NAME_ELECTION_EVENT_CONTEXT_PAYLOAD = "electionEventContextPayload.json";

	public static final String CONFIG_FILE_NAME_SETUP_COMPONENT_PUBLIC_KEYS_PAYLOAD = "setupComponentPublicKeysPayload.json";

	public static final String CONFIG_SETUP_COMPONENT_ELECTORAL_BOARD_HASHES_PAYLOAD = "setupComponentElectoralBoardHashesPayload.json";

	public static final String CONFIG_FILE_NAME_CONFIGURATION_ANONYMIZED = "configuration-anonymized.xml";

	public static final String CONFIG_FILE_NAME_CONFIGURATION_ANONYMIZED_SIGN = "configuration-anonymized.xml.p7";

	public static final String CONFIG_FILE_NAME_TENANT_CA_PATTERN = "tenant-%s-CA.pem";

	public static final String DBDUMP_FILE_NAME = "db_dump.json";

	public static final String SETUP_SECRET_KEY_FILE_NAME = "setupSecretKey.json";

	public static final String SETUP_KEY_PAIR_FILE_NAME = "setupKeyPair.json";

	public static final String SETUP_COMPONENT_EVOTING_PRINT_XML = "evoting-print_%s.xml";

	public static final String TALLY_COMPONENT_DECRYPT_XML = "evoting-decrypt_%s.xml";

	public static final String TALLY_COMPONENT_ECH_0110_XML = "eCH-0110_%s.xml";

	public static final String TALLY_COMPONENT_ECH_0222_XML = "eCH-0222_%s.xml";

	// ////////////////////////////////////
	//
	// directories
	//
	// ////////////////////////////////////

	public static final String CONFIG_DIR_NAME_BALLOTBOXES = "ballotBoxes";

	public static final String CONFIG_DIR_NAME_BALLOTS = "ballots";

	public static final String CONFIG_DIR_NAME_CUSTOMER = "CUSTOMER";

	public static final String CONFIG_DIR_NAME_ELECTIONINFORMATION = "electionInformation";

	public static final String CONFIG_DIR_NAME_OFFLINE = "OFFLINE";

	public static final String CONFIG_DIR_NAME_VERIFICATION_CARD_SECRET_KEYS = "verificationCardSecretKeys";

	public static final String CONFIG_DIR_NAME_PRIMES_MAPPING_TABLES = "primesMappingTables";

	public static final String CONFIG_DIR_NAME_ONLINE = "ONLINE";

	public static final String CONFIG_DIR_NAME_OUTPUT = "output";

	public static final String CONFIG_DIR_NAME_INPUT = "input";

	public static final String CONFIG_DIR_NAME_PRINTING = "printing";

	public static final String CONFIG_DIR_NAME_VOTEVERIFICATION = "voteVerification";

	public static final String CSR_FOLDER = "csr";

	public static final String SDM_DIR_NAME = "sdm";

	public static final String SDM_LANGS_DIR_NAME = "langs";

	public static final String CONFIG_FILES_BASE_DIR = SDM_DIR_NAME + "/config";

	public static final String INTEGRATION_FILES_BASE_DIR = SDM_DIR_NAME + "/integration";

	public static final String INTEGRATION_DIR_NAME_ELECTION_EVENTS = "electionEvents";

	public static final String INTEGRATION_DIR_NAME_OUTPUT = "output";

	public static final String INTEGRATION_DIR_NAME_INPUT = "input";

	// ////////////////////////////////////
	//
	// lengths
	//
	// ////////////////////////////////////

	public static final int SMART_CARD_LABEL_MAX_LENGTH = 32;

	public static final int SVK_LENGTH = 24;

	// ////////////////////////////////////
	//
	// tags and miscellaneous constants
	//
	// ////////////////////////////////////

	public static final String BALLOT_BOX_ID = "ballotBoxId";

	public static final String BALLOT_ID = "ballotId";

	public static final String SETUP_COMPONENT_VERIFICATION_DATA_FILENAME = "setupComponentVerificationDataPayload";

	public static final String CONFIG_FILE_CONTROL_COMPONENT_CODE_SHARES_PAYLOAD = "controlComponentCodeSharesPayload";

	public static final String CHUNK_ID_PARAM = "chunkId";

	public static final String CHUNK_COUNT_PARAM = "chunkCount";

	public static final String ELECTION_EVENT_ID = "electionEventId";

	public static final String MESSAGE_DIGEST_ALGORITHM = "SHA-256";

	public static final String VERIFICATION_CARD_SET_ID = "verificationCardSetID";

	public static final String VERIFICATION_CARD_SET_ID_PARAM = "verificationCardSetId";

	public static final String VOTING_CARD_SET_ID = "votingCardSetId";

	//////////////
	///
	/// OTHER CONSTANTS
	///
	///////////////////

	public static final int BASE16_ID_LENGTH = 32;

	public static final String ADMINISTRATION_BOARD_LABEL = "administrationBoard";

	public static final String MINIMUM_THRESHOLD = "minimumThreshold";

	public static final String MIX_DEC_KEY_LABEL = "mixDecKey";

	public static final String NULL_ELECTION_EVENT_ID = "";

	private Constants() {
	}

}
