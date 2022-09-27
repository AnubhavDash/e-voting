/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.application.xml;

import javax.xml.stream.Location;

/**
 * Class copied from <a
 * href="https://github.com/nilsaellen/xml-extractor/blob/master/src/main/java/ch/galinet/xml/extractor/XmlValidationProblem.java">this file</a>.
 * <p>
 * It will be soon imported as a library, so no refactor has been done to the code to follow the e-voting convention.
 */
public class XmlValidationProblem {
    public static final int SEVERITY_WARNING = 1;
    public static final int SEVERITY_ERROR = 2;
    public static final int SEVERITY_FATAL = 3;

    private final Location location;
    private final String message;
    private final int severity;
    private final String type;

    public XmlValidationProblem(final Location location, final String message, final int severity, final String type) {
        this.location = location;
        this.message = message;
        this.severity = severity;
        this.type = type;
    }

    public Location getLocation() {
        return location;
    }

    public String getMessage() {
        return message;
    }

    public int getSeverity() {
        return severity;
    }

    public String getType() {
        return type;
    }
}
