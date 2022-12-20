/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.authentication.services.domain.model.authentication;

import static org.junit.Assert.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExpectedException;
import org.junit.runner.RunWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.mockito.junit.MockitoJUnitRunner;

import ch.post.it.evoting.domain.election.model.certificate.CertificateEntity;
import ch.post.it.evoting.votingserver.authentication.services.domain.model.adminboard.AdminBoard;
import ch.post.it.evoting.votingserver.authentication.services.domain.model.adminboard.AdminBoardRepository;
import ch.post.it.evoting.votingserver.commons.beans.exceptions.ResourceNotFoundException;
import ch.post.it.evoting.votingserver.commons.infrastructure.remote.service.RemoteCertificateService;

@RunWith(MockitoJUnitRunner.class)
public class CredentialInformationFactoryTest {

	public static final String ELECTION_EVENT_ID = "100";
	public static final String TENANT_ID = "100";
	public static final String ADMIN_BOARD_ID = "100";
	private static final String JSON = "{}";

	@InjectMocks
	private final CredentialInformationFactory credentialInformationFactory = new CredentialInformationFactory();

	@Rule
	public ExpectedException expectedException = ExpectedException.none();

	@Mock
	private AuthenticationCertsRepository authenticationCertsRepository;

	@Mock
	private AdminBoardRepository adminBoardRepository;

	@Mock
	private RemoteCertificateService remoteCertificateService;

	@Mock
	private AuthenticationCerts authenticationCerts;

	@Mock
	private CertificateEntity certificateEntity;

	@Mock
	private AdminBoard adminBoard;

	@Before
	public void init() {
		MockitoAnnotations.openMocks(this.getClass());
	}

	@Test
	public void buildCertificates() throws ResourceNotFoundException {

		mockCertificatesInfo();
		assertNotNull(credentialInformationFactory.buildAuthenticationCertificates(TENANT_ID, ELECTION_EVENT_ID));
	}

	@Test
	public void buildCertificatesResourceNotFound() throws ResourceNotFoundException {

		expectedException.expect(ResourceNotFoundException.class);
		when(authenticationCertsRepository.findByTenantIdElectionEventId(anyString(), anyString()))
				.thenThrow(new ResourceNotFoundException("exception"));
		credentialInformationFactory.buildAuthenticationCertificates(TENANT_ID, ELECTION_EVENT_ID);
	}

	private void mockCertificatesInfo() throws ResourceNotFoundException {
		when(authenticationCertsRepository.findByTenantIdElectionEventId(anyString(), anyString())).thenReturn(authenticationCerts);
		when(adminBoardRepository.findByTenantIdElectionEventId(anyString(), anyString())).thenReturn(adminBoard);
		when(adminBoard.getAdminBoardId()).thenReturn(ADMIN_BOARD_ID);
		when(authenticationCerts.getJson()).thenReturn(JSON);
		when(remoteCertificateService.getAdminBoardCertificate(anyString())).thenReturn(certificateEntity);
		when(remoteCertificateService.getTenantCACertificate(anyString())).thenReturn(certificateEntity);
		when(certificateEntity.getCertificateContent()).thenReturn("certificateContent");
	}

}
