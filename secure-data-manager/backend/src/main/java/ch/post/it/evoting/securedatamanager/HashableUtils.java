/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager;

import java.util.stream.Collector;
import java.util.stream.Collectors;

import javax.xml.datatype.XMLGregorianCalendar;

import ch.post.it.evoting.cryptoprimitives.hashing.Hashable;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableList;
import ch.post.it.evoting.cryptoprimitives.hashing.HashableString;

public interface HashableUtils {
	static Collector<String, ?, HashableList> stringsToHashableList() {
		return Collectors.mapping(HashableString::from, HashableList.toHashableList());
	}

	static Hashable fromDate(final XMLGregorianCalendar calendar) {
		return HashableString.from(calendar.toXMLFormat());
	}
}
