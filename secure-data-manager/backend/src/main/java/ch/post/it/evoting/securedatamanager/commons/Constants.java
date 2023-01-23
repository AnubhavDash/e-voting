/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.commons;

public final class Constants {

	public static final String HUNDRED = "100";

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

	public static final String CSV_GLOB = "*" + CSV;

	public static final String JSON = ".json";

	public static final String KEY = ".key";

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

	public static final String CONFIG_FILE_NAME_SETUP_COMPONENT_VERIFICATION_CARD_KEYSTORES_PAYLOAD = "setupComponentVerificationCardKeystoresPayload.json";

	public static final String CONFIG_FILE_NAME_VERIFICATION_CARD_SECRET_KEY = "verificationCardSecretKey-%s.json";

	public static final String CONFIG_FILE_NAME_ELECTION_EVENT_CONTEXT_PAYLOAD = "electionEventContextPayload.json";

	public static final String CONFIG_FILE_NAME_SETUP_COMPONENT_PUBLIC_KEYS_PAYLOAD = "setupComponentPublicKeysPayload.json";

	public static final String CONFIG_SETUP_COMPONENT_ELECTORAL_BOARD_HASHES_PAYLOAD = "setupComponentElectoralBoardHashesPayload.json";

	public static final String CONFIG_FILE_NAME_CONFIGURATION_ANONYMIZED = "configuration-anonymized.xml";

	public static final String CONFIG_FILE_NAME_CONFIGURATION_ANONYMIZED_SIGN = "configuration-anonymized.xml.p7";

	public static final String CONFIG_FILE_NAME_TENANT_CA_PATTERN = "tenant-%s-CA.pem";

	public static final String CONFIG_VERIFICATION_CARD_SECRET_KEYS_DIRECTORY = "verificationCardSecretKeys";

	public static final String CONFIG_BALLOT_CASTING_KEYS_DIRECTORY = "ballotCastingKeys";

	public static final String CONFIG_START_VOTING_KEYS_DIRECTORY = "startVotingKeys";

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

	public static final String PRIMES_MAPPING_TABLES_DIR = "primesMappingTables";

	public static final String CONFIG_DIR_NAME_ONLINE = "ONLINE";

	public static final String CONFIG_DIR_NAME_OUTPUT = "output";

	public static final String CONFIG_DIR_NAME_INPUT = "input";

	public static final String CONFIG_DIR_NAME_PRINTING = "printing";

	public static final String CONFIG_DIR_NAME_VOTERMATERIAL = "voterMaterial";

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

	public static final int NUM_DIGITS_BALLOT_CASTING_KEY = 9;

	public static final int SMART_CARD_LABEL_MAX_LENGTH = 32;

	public static final int SVK_LENGTH = 24;

	// ////////////////////////////////////
	//
	// tags and miscellaneous constants
	//
	// ////////////////////////////////////

	public static final String ADMIN_BOARD_ID = "adminBoardId";

	public static final String BALLOT_BOX_ID = "ballotBoxId";

	public static final String BALLOT_ID = "ballotId";

	public static final String BASE_PATH = "basePath";

	public static final String SETUP_COMPONENT_VERIFICATION_DATA_FILENAME = "setupComponentVerificationDataPayload";

	public static final String CONFIG_FILE_CONTROL_COMPONENT_CODE_SHARES_PAYLOAD = "controlComponentCodeSharesPayload";

	public static final String CONFIG_FILE_NAME_VOTER_INFORMATION = "voterInformation";

	public static final String CREDENTIAL_ID = "credentialid";

	public static final String CHUNK_ID_PARAM = "chunkId";

	public static final String CHUNK_COUNT_PARAM = "chunkCount";

	public static final String ELECTION_EVENT_ID = "electionEventId";

	public static final String ELECTORAL_AUTHORITY_ID = "electoralAuthorityId";

	public static final String ERROR_COUNT = "errorCount";

	public static final String GENERATED_VC_COUNT = "generatedVotingCardCount";

	public static final String JOB_ID_CANNOT_BE_NULL = "jobId cannot be null";

	public static final String JOB_INSTANCE_ID = "jobInstanceId";

	public static final String MESSAGE_DIGEST_ALGORITHM = "SHA-256";

	public static final String NUMBER_VOTING_CARDS = "numberVotingCards";

	public static final String PLATFORM_ROOT_CA_CERTIFICATE = "platformRootCACertificate";

	public static final String PARTIAL_PRINTING_DATA = "partialPrintingData";

	public static final String PRINTING_DATA = "printingData";

	public static final String SALT_CREDENTIAL_ID = "saltCredentialId";

	public static final String SAVING_SIGNATURE = "Saving signature";

	public static final String SIGNING_FILE = "Signing file";

	public static final String TENANT_ID = "tenantId";

	public static final String VALIDITY_PERIOD_END = "validityPeriodEnd";

	public static final String VALIDITY_PERIOD_START = "validityPeriodStart";

	public static final String VERIFICATION_CARD_SET_ID = "verificationCardSetID";

	public static final String VERIFICATION_CARD_SET_ID_PARAM = "verificationCardSetId";

	public static final String VOTING_CARD_SET_GENERATION = "votingcardset-generation";

	public static final String VOTING_CARD_SET_ID = "votingCardSetId";

	public static final String VOTING_CARD_SET_NAME = "votingCardSetName";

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
