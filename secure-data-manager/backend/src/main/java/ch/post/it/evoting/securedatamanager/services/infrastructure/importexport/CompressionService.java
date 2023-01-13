/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.infrastructure.importexport;

import static ch.post.it.evoting.cryptoprimitives.utils.Conversions.byteArrayToString;
import static ch.post.it.evoting.cryptoprimitives.utils.Conversions.stringToByteArray;
import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static java.nio.file.attribute.AclEntryFlag.DIRECTORY_INHERIT;
import static java.nio.file.attribute.AclEntryFlag.FILE_INHERIT;
import static java.nio.file.attribute.AclEntryPermission.APPEND_DATA;
import static java.nio.file.attribute.AclEntryPermission.DELETE;
import static java.nio.file.attribute.AclEntryPermission.EXECUTE;
import static java.nio.file.attribute.AclEntryPermission.READ_ACL;
import static java.nio.file.attribute.AclEntryPermission.READ_ATTRIBUTES;
import static java.nio.file.attribute.AclEntryPermission.READ_DATA;
import static java.nio.file.attribute.AclEntryPermission.READ_NAMED_ATTRS;
import static java.nio.file.attribute.AclEntryPermission.SYNCHRONIZE;
import static java.nio.file.attribute.AclEntryPermission.WRITE_ATTRIBUTES;
import static java.nio.file.attribute.AclEntryPermission.WRITE_DATA;
import static java.nio.file.attribute.AclEntryPermission.WRITE_NAMED_ATTRS;
import static java.nio.file.attribute.AclEntryType.ALLOW;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.AclEntry;
import java.nio.file.attribute.AclFileAttributeView;
import java.nio.file.attribute.PosixFilePermissions;
import java.nio.file.attribute.UserPrincipal;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.google.common.primitives.Bytes;

import ch.post.it.evoting.cryptoprimitives.hashing.Argon2;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2Context;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2Factory;
import ch.post.it.evoting.cryptoprimitives.hashing.Argon2Hash;
import ch.post.it.evoting.cryptoprimitives.math.Base64;
import ch.post.it.evoting.cryptoprimitives.math.BaseEncodingFactory;
import ch.post.it.evoting.cryptoprimitives.symmetric.Symmetric;
import ch.post.it.evoting.cryptoprimitives.symmetric.SymmetricCiphertext;
import ch.post.it.evoting.cryptoprimitives.symmetric.SymmetricFactory;

import net.lingala.zip4j.io.inputstream.ZipInputStream;
import net.lingala.zip4j.io.outputstream.ZipOutputStream;
import net.lingala.zip4j.model.LocalFileHeader;
import net.lingala.zip4j.model.ZipParameters;
import net.lingala.zip4j.model.enums.CompressionMethod;
import net.lingala.zip4j.model.enums.EncryptionMethod;

/**
 * Zip and unzip files.
 */
@Service
public class CompressionService {

	private static final Logger LOGGER = LoggerFactory.getLogger(CompressionService.class);

	private static final int ARGON2ID_SALT_LENGTH = 16;
	private static final int AES_GCM_NONCE_LENGTH = 12;
	private final String importExportZipPassword;
	private final Argon2Context argon2Config = new Argon2Context(21, 8, 2);

	CompressionService(
			@Value("${import.export.zip.password}")
			final String importExportZipPassword
	) {
		this.importExportZipPassword = importExportZipPassword;
	}

	/**
	 * Zip the content of a given directory and return the result as a byte array.
	 *
	 * @param directoryToZip the path to the directory's content which must be zipped. Must be non-null.
	 * @return a byte[] containing the generated zip file
	 */
	public byte[] zipDirectory(final Path directoryToZip) throws IOException {

		checkNotNull(directoryToZip);
		checkArgument(Files.isDirectory(directoryToZip), "directoryToZip is not a directory. [%s]", directoryToZip);

		secureDirectory(directoryToZip);

		final ZipParameters zipParameters = new ZipParameters();
		zipParameters.setEncryptFiles(false);
		zipParameters.setEncryptionMethod(EncryptionMethod.ZIP_STANDARD);
		zipParameters.setCompressionMethod(CompressionMethod.DEFLATE);

		try (final ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
			try (final ZipOutputStream zos = new ZipOutputStream(baos)) {
				try (final Stream<Path> paths = Files.walk(directoryToZip)) {
					for (final Path path : paths.toList()) {
						if (!Files.isDirectory(path)) {
							final String zipEntryName = directoryToZip.relativize(path).toString();
							final byte[] buffer = new byte[1024];
							try (FileInputStream fis = new FileInputStream(path.toFile())) {
								zipParameters.setFileNameInZip(zipEntryName);
								zos.putNextEntry(zipParameters);
								int length;
								while ((length = fis.read(buffer)) != -1) {
									zos.write(buffer, 0, length);
								}
								zos.closeEntry();
							}
						}
					}
				}
			}
			return encodeZipWithAEAD(baos);
		}
	}

	private byte[] encodeZipWithAEAD(final ByteArrayOutputStream baos) {
		final Argon2 argon2 = Argon2Factory.createArgon2(argon2Config);
		final Base64 base64 = BaseEncodingFactory.createBase64();

		final Argon2Hash argon2Hash = argon2.genArgon2id(stringToByteArray(importExportZipPassword));
		final byte[] derivedKey = argon2Hash.getTag();
		final byte[] salt = argon2Hash.getSalt();

		final Symmetric symmetric = SymmetricFactory.createSymmetric();

		final SymmetricCiphertext symmetricCiphertext = symmetric.genCiphertextSymmetric(derivedKey, baos.toByteArray(),
				Collections.emptyList());

		final byte[] ciphertext = symmetricCiphertext.getCiphertext();
		final byte[] nonce = symmetricCiphertext.getNonce();

		final String base64EncodedZip = base64.base64Encode(Bytes.concat(ciphertext, nonce, salt));
		return stringToByteArray(base64EncodedZip);
	}

	/**
	 * Unzip a given zip file as byte array to a given destinationDirectory.
	 *
	 * @param encodedZip           the byte[] of the zip file. Must be non-null.
	 * @param destinationDirectory a directory which exists and is empty
	 */
	public void unzipToDirectory(final byte[] encodedZip, final Path destinationDirectory) throws IOException {
		checkNotNull(encodedZip);
		checkNotNull(destinationDirectory);
		checkArgument(Files.isDirectory(destinationDirectory), "destination is not an existing directory. [destinationDirectory : %s]",
				destinationDirectory);
		checkArgument(isDirEmpty(destinationDirectory), "destination directory is not empty. [destinationDirectory : %s]", destinationDirectory);

		secureDirectory(destinationDirectory);

		final Base64 base64Decoder = BaseEncodingFactory.createBase64();
		base64Decoder.base64Decode(byteArrayToString(encodedZip));

		final byte[] decodedZipFile;
		final Base64 base64 = BaseEncodingFactory.createBase64();
		final byte[] combinedKeystore = base64.base64Decode(byteArrayToString(encodedZip));

		decodedZipFile = decodeAEADZipFile(combinedKeystore);

		try (final ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(decodedZipFile))) {
			LocalFileHeader entry;
			while ((entry = zis.getNextEntry()) != null) {
				final Path fileLocation = destinationDirectory.resolve(entry.getFileName());
				if (!Files.exists(fileLocation.getParent())) {
					Files.createDirectories(fileLocation.getParent());
				}

				final String canonicalDestinationDirPath = destinationDirectory.toFile().getCanonicalPath();
				final String canonicalFileLocation = fileLocation.toFile().getCanonicalPath();

				if (canonicalFileLocation.startsWith(canonicalDestinationDirPath + File.separator)) {
					final byte[] buffer = new byte[1024];
					try (final FileOutputStream fos = new FileOutputStream(fileLocation.toFile())) {
						int len;
						while ((len = zis.read(buffer)) != -1) {
							fos.write(buffer, 0, len);
						}
					}
				} else {
					LOGGER.warn("The zip file contains an unexpected file. [canonicalFileLocation:{}]", canonicalFileLocation);
				}
			}
		}
	}

	private byte[] decodeAEADZipFile(final byte[] combinedKeystore) {

		final byte[] decodedZipFile;

		final byte[] ciphertext = new byte[combinedKeystore.length - (AES_GCM_NONCE_LENGTH + ARGON2ID_SALT_LENGTH)];
		final byte[] nonce = new byte[AES_GCM_NONCE_LENGTH];
		final byte[] salt = new byte[ARGON2ID_SALT_LENGTH];

		System.arraycopy(combinedKeystore, 0, ciphertext, 0, ciphertext.length);
		System.arraycopy(combinedKeystore, ciphertext.length, nonce, 0, AES_GCM_NONCE_LENGTH);
		System.arraycopy(combinedKeystore, ciphertext.length + AES_GCM_NONCE_LENGTH, salt, 0, ARGON2ID_SALT_LENGTH);

		final Argon2 argon2 = Argon2Factory.createArgon2(argon2Config);

		var derivedKey = argon2.getArgon2id(stringToByteArray(importExportZipPassword), salt);
		final Symmetric symmetric = SymmetricFactory.createSymmetric();
		decodedZipFile = symmetric.getPlaintextSymmetric(derivedKey, ciphertext, nonce, Collections.emptyList());
		return decodedZipFile;
	}

	private static boolean isDirEmpty(final Path directory) throws IOException {
		try (DirectoryStream<Path> dirStream = Files.newDirectoryStream(directory)) {
			return !dirStream.iterator().hasNext();
		}
	}

	private void secureDirectory(final Path path) throws IOException {
		final String POSIX_FILE_ATTRIBUTE_VIEW = "posix";
		final String ACL_FILE_ATTRIBUTE_VIEW = "acl";
		final String POSIX_USER_ONLY_PERMISSION = "rwx------";

		final Set<String> supportedFileAttributeViews = path.getFileSystem().supportedFileAttributeViews();
		if (supportedFileAttributeViews.contains(POSIX_FILE_ATTRIBUTE_VIEW)) {
			LOGGER.debug("File system supports POSIX, setting permission");
			Files.setPosixFilePermissions(path, PosixFilePermissions.fromString(POSIX_USER_ONLY_PERMISSION));
		} else if (supportedFileAttributeViews.contains(ACL_FILE_ATTRIBUTE_VIEW)) {
			LOGGER.debug("File system supports ACL, setting permission");
			final UserPrincipal fileOwner = Files.getOwner(path);

			final AclFileAttributeView view = Files.getFileAttributeView(path, AclFileAttributeView.class, LinkOption.NOFOLLOW_LINKS);

			final AclEntry entry = AclEntry.newBuilder()
					.setType(ALLOW)
					.setPrincipal(fileOwner)
					.setFlags(DIRECTORY_INHERIT,
							FILE_INHERIT)
					.setPermissions(WRITE_NAMED_ATTRS,
							WRITE_ATTRIBUTES,
							DELETE,
							WRITE_DATA,
							READ_ACL,
							APPEND_DATA,
							READ_ATTRIBUTES,
							READ_DATA,
							EXECUTE,
							SYNCHRONIZE,
							READ_NAMED_ATTRS)
					.build();

			final List<AclEntry> acl = List.of(entry);
			view.setAcl(acl);
		}
	}
}
