/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.config.commons.utils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Adapter of jackson mapper to execute common transformations (from java to json, from json to java, from java to file and from file to java)
 */
@Component
public class ConfigObjectMapper {

	private final ObjectMapper mapper = new ObjectMapper();

	public <T> T fromJSONFileToJava(final File src, final Class<T> valueType) throws IOException {
		return mapper.readValue(src, valueType);
	}

	public <T> T fromJSONStreamToJava(final InputStream src, final Class<T> valueType) throws IOException {
		return mapper.readValue(src, valueType);
	}

}
