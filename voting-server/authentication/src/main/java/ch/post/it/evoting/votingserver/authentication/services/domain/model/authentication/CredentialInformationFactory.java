/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.authentication.services.domain.model.authentication;

import javax.ejb.Stateless;
import javax.inject.Inject;
import javax.json.JsonObjectBuilder;

import ch.post.it.evoting.domain.election.model.certificate.CertificateEntity;
import ch.post.it.evoting.votingserver.authentication.services.domain.model.adminboard.AdminBoard;
import ch.post.it.evoting.votingserver.authentication.services.domain.model.adminboard.AdminBoardRepository;
import ch.post.it.evoting.votingserver.authentication.services.infrastructure.remote.AuRemoteCertificateService;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.service.RemoteCertificateService;
import ch.post.it.evoting.votingserver.commons.util.JsonUtils;

/**
 * Factory for building authentication information.
 */
@Stateless
public class CredentialInformationFactory {

	public static final String ADMINISTRATION_BOARD_CN_PREFIX = "AdministrationBoard ";

	@Inject
	private AuthenticationCertsRepository authenticationCertsRepository;

	@Inject
	private AdminBoardRepository adminBoardRepository;

	@Inject
	@AuRemoteCertificateService
	private RemoteCertificateService remoteCertificateService;

	private AuthenticationCerts buildCertificatesInfo(final String tenantId, final String electionEventId) throws ResourceNotFoundException {
		// get certificates
		AuthenticationCerts certificates = authenticationCertsRepository.findByTenantIdElectionEventId(tenantId, electionEventId);
		AdminBoard adminBoard = adminBoardRepository.findByTenantIdElectionEventId(tenantId, electionEventId);
		final String adminBoardCommonName = ADMINISTRATION_BOARD_CN_PREFIX + adminBoard.getAdminBoardId();
		CertificateEntity adminBoardCertificateEntity = remoteCertificateService.getAdminBoardCertificate(adminBoardCommonName);
		CertificateEntity tenantCA = remoteCertificateService.getTenantCACertificate(tenantId);

		JsonObjectBuilder certificateJsonBuilder = JsonUtils.jsonObjectToBuilder(JsonUtils.getJsonObject(certificates.getJson()));
		certificateJsonBuilder.add("adminBoard", adminBoardCertificateEntity.getCertificateContent());
		certificateJsonBuilder.add("tenantCA", tenantCA.getCertificateContent());
		certificates.setJson(certificateJsonBuilder.build().toString());

		return certificates;
	}

	/**
	 * Builds a credential information according to the set of input parameters.
	 *
	 * @param tenantId        - the identifier of the tenant.
	 * @param electionEventId - the identifier of the election event. - the identifier of the credential.
	 * @return a credential information setting up with the corresponding information.
	 * @throws ResourceNotFoundException - if credential data which is part of authentication information can not be found.
	 */
	public AuthenticationCerts buildAuthenticationCertificates(final String tenantId, final String electionEventId) throws ResourceNotFoundException {

		return buildCertificatesInfo(tenantId, electionEventId);
	}
}
