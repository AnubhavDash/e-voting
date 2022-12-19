/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.extendedauthentication.services.domain.validation;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.time.ZonedDateTime;
import java.util.Base64;

import org.apache.commons.lang3.StringUtils;
import org.junit.BeforeClass;

import ch.post.it.evoting.cryptolib.api.asymmetric.AsymmetricServiceAPI;
import ch.post.it.evoting.cryptolib.api.certificates.CertificatesServiceAPI;
import ch.post.it.evoting.cryptolib.api.exceptions.GeneralCryptoLibException;
import ch.post.it.evoting.cryptolib.asymmetric.service.AsymmetricService;
import ch.post.it.evoting.cryptolib.certificates.bean.CertificateParameters;
import ch.post.it.evoting.cryptolib.certificates.factory.X509CertificateGenerator;
import ch.post.it.evoting.cryptolib.certificates.factory.builders.CertificateDataBuilder;
import ch.post.it.evoting.cryptolib.certificates.service.CertificatesService;
import ch.post.it.evoting.domain.election.model.authentication.AuthenticationToken;
import ch.post.it.evoting.domain.election.model.information.VoterInformation;
import ch.post.it.evoting.votingserver.commons.util.DateUtils;

/**
 * General class for creating cryptographic data to be tested
 */
public class ValidationTestBase {

	private static final String TOKEN_ID = "8f24520bc9e346cd951289b9676567f6";
	private static final String GENERIC_ID = "1";
	private static final String COUNTRY = "CH";
	private static final String SWISSPOST = "SWISSPOST";

	protected static CertificatesServiceAPI certificatesService;

	private static AsymmetricServiceAPI asymmetricService;

	protected final CertificateDataBuilder certificateDataBuilder = new CertificateDataBuilder();
	protected X509CertificateGenerator certificateGenerator = new X509CertificateGenerator(certificatesService, certificateDataBuilder);

	@BeforeClass
	public static void init() {
		asymmetricService = new AsymmetricService();

		certificatesService = new CertificatesService();
	}

	/**
	 * Generates an AuthToken
	 */
	protected AuthenticationToken generateToken(final String tenantId, final String electionEventId) {
		final AuthenticationToken token = new AuthenticationToken();
		final VoterInformation voterInformation = new VoterInformation();
		voterInformation.setBallotBoxId(GENERIC_ID);
		voterInformation.setBallotId(GENERIC_ID);
		voterInformation.setCredentialId(GENERIC_ID);
		voterInformation.setElectionEventId(electionEventId);
		voterInformation.setVerificationCardId(GENERIC_ID);
		voterInformation.setVerificationCardSetId(GENERIC_ID);
		voterInformation.setVotingCardId(GENERIC_ID);
		voterInformation.setTenantId(tenantId);
		voterInformation.setVotingCardSetId(GENERIC_ID);
		token.setVoterInformation(voterInformation);
		token.setId(TOKEN_ID);
		return token;
	}

	/**
	 * Signs an authenticationToken
	 */
	protected void signToken(final PrivateKey privateKey, final AuthenticationToken token) throws GeneralCryptoLibException {

		token.setTimestamp(DateUtils.getTimestamp());

		final byte[] bytesToSign = StringUtils.join(token.getFieldsAsStringArray()).getBytes(StandardCharsets.UTF_8);
		final byte[] signature = asymmetricService.sign(privateKey, bytesToSign);

		token.setSignature(Base64.getEncoder().encodeToString(signature));
	}

	protected KeyPair getKeyPairForSigning() {
		return asymmetricService.getKeyPairForSigning();
	}

	protected CertificateParameters createCertificateParameters(final String commonName) {
		final ZonedDateTime now = ZonedDateTime.now();
		final CertificateParameters params = new CertificateParameters();
		params.setType(CertificateParameters.Type.SIGN);
		params.setUserIssuerCn(commonName);
		params.setUserIssuerCountry(COUNTRY);
		params.setUserIssuerOrg(SWISSPOST);
		params.setUserIssuerOrgUnit(SWISSPOST);
		params.setUserNotAfter(now.plusYears(1));
		params.setUserNotBefore(now);
		params.setUserSubjectCn(commonName);
		params.setUserSubjectCountry(COUNTRY);
		params.setUserSubjectOrg(SWISSPOST);
		params.setUserSubjectOrgUnit(SWISSPOST);
		return params;
	}

}
