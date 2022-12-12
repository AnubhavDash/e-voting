/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.votingserver.commons.beans.validation;

import java.security.cert.Certificate;

import javax.ejb.Local;

import ch.post.it.evoting.cryptolib.api.exceptions.GeneralCryptoLibException;
import ch.post.it.evoting.cryptolib.certificates.configuration.X509CertificateValidationResult;
import ch.post.it.evoting.cryptolib.certificates.utils.CryptographicOperationException;

@Local
public interface CertificateValidationService {

	/**
	 * Validate a certificate against its parent.
	 * <p>
	 * This validation process involves the follow:
	 * <ul>
	 * <li>Validate that the certificate is not a CA.</li>
	 * <li>Validate the certificate chain.</li>
	 * <li>Validate the certificate again its parent.</li>
	 * </ul>
	 *
	 * @param certificateToValidate the certificate to validate.
	 * @param parentCertificate     the parent certificate of the certificate to validate.
	 * @return the result of the validations.
	 */
	CertificateValidationResult validateCertificate(Certificate certificateToValidate, Certificate parentCertificate)
			throws GeneralCryptoLibException, CryptographicOperationException;

	/**
	 * Validate a root certificate.
	 *
	 * @param certificateToValidate the root certificate to validate.
	 * @return the result of the validations.
	 */
	X509CertificateValidationResult validateRootCertificate(Certificate certificateToValidate) throws CryptographicOperationException;

	/**
	 * Validate a intermediate CA certificate.
	 *
	 * @param certificateToValidate the root certificate to validate.
	 * @return the result of the validations.
	 * @throws GeneralCryptoLibException
	 */
	X509CertificateValidationResult validateIntermediateCACertificate(Certificate certificateToValidate, Certificate parentCertificate)
			throws CryptographicOperationException, GeneralCryptoLibException;

}
