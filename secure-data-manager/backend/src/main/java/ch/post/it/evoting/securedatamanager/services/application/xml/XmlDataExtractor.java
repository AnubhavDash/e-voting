/*
 * (c) Copyright 2022 Swiss Post Ltd.
 */
package ch.post.it.evoting.securedatamanager.services.application.xml;

import static com.google.common.base.Preconditions.checkNotNull;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.function.Consumer;

import javax.xml.bind.JAXBContext;
import javax.xml.bind.JAXBException;
import javax.xml.bind.Unmarshaller;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;

import org.codehaus.stax2.XMLStreamReader2;
import org.codehaus.stax2.ri.Stax2ReaderAdapter;
import org.codehaus.stax2.validation.ValidationProblemHandler;
import org.codehaus.stax2.validation.XMLValidationException;
import org.codehaus.stax2.validation.XMLValidationProblem;
import org.codehaus.stax2.validation.XMLValidationSchema;
import org.codehaus.stax2.validation.XMLValidationSchemaFactory;

/**
 * Class copied from <a
 * href="https://github.com/nilsaellen/xml-extractor/blob/master/src/main/java/ch/galinet/xml/extractor/XmlDataExtractor.java">this file</a>.
 * <p>
 * It will be soon imported as a library, so no refactor has been done to the code to follow the e-voting convention.
 */
public class XmlDataExtractor {
    private final XMLStreamReader2 reader;
    private final Unmarshaller unmarshaller;
    private CustomValidationHandler validationHandler;

    private Class iteratorClass;
    private String iteratorPath;

    private final HashMap<String, Consumer> elements = new HashMap<>();
    private final HashMap<String, Class> classes = new HashMap<>();

    private final LinkedList<String> actualParsingThroughTags = new LinkedList<>();

    public XmlDataExtractor(final String xmlFileLocation, final URL xsdLocation, final Class jaxbFactoryClass)
            throws XMLStreamException, JAXBException, IOException {
        this(new FileInputStream(xmlFileLocation), xsdLocation, jaxbFactoryClass);
    }

    public XmlDataExtractor(final InputStream input, final URL xsdLocation, final Class jaxbFactoryClass)
            throws XMLStreamException, JAXBException, IOException {
        this(input, xsdLocation.openStream(), jaxbFactoryClass);
    }

    public XmlDataExtractor(final InputStream input, final InputStream xsdContent, final Class jaxbFactoryClass)
            throws XMLStreamException, JAXBException {
        checkNotNull(input);
        checkNotNull(xsdContent);
        checkNotNull(jaxbFactoryClass);

        unmarshaller = JAXBContext.newInstance(jaxbFactoryClass).createUnmarshaller();

        final XMLInputFactory xmlInputFactory = XMLInputFactory.newInstance();
        xmlInputFactory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        xmlInputFactory.setProperty(XMLInputFactory.SUPPORT_DTD, false);

        reader = Stax2ReaderAdapter.wrapIfNecessary(xmlInputFactory.createXMLStreamReader(input, "UTF-8"));
        if (xsdContent != null) {
            final XMLValidationSchemaFactory sf = XMLValidationSchemaFactory.newInstance(XMLValidationSchema.SCHEMA_ID_W3C_SCHEMA);
            final XMLValidationSchema sv = sf.createSchema(xsdContent);
            validationHandler = new CustomValidationHandler();
            reader.setValidationProblemHandler(validationHandler);
            reader.validateAgainst(sv);
        }
    }

    public <T> Iterable<T> process(final String path, Class<T> clazz) {
        checkNotNull(path);
        checkNotNull(clazz);

        iteratorPath = path;
        iteratorClass = clazz;
        return new XmlDataExtractorIterable<>();
    }

    public <T> void addElementListener(final String path, final Class<T> clazz, final Consumer<T> consumer) {
        checkNotNull(path);
        checkNotNull(clazz);
        checkNotNull(consumer);

        elements.put(path, consumer);
        classes.put(path, clazz);
    }

    public void addValidationProblemListener(final Consumer<XmlValidationProblem> consumer) {
        checkNotNull(consumer);

        if (validationHandler != null) {
            validationHandler.addValidationProblemConsumer(consumer);
        } else {
            throw new RuntimeException("No XSD defined in constructor, unable to process any validation");
        }
    }

    public void process() throws JAXBException, XMLStreamException {
        process(null);
    }

    private Object process(final String stopProcessingPath) throws JAXBException, XMLStreamException {
        checkNotNull(stopProcessingPath);

        while (reader.hasNext()) {
            if (reader.getEventType() == XMLStreamConstants.START_ELEMENT) {
                actualParsingThroughTags.add(reader.getLocalName());

                final String actualPath = "/" + String.join("/", actualParsingThroughTags);

                final boolean elementStep = elements.containsKey(actualPath);
                final boolean stopProcessingStep = actualPath.equals(stopProcessingPath);

                if (elementStep || stopProcessingStep) {
                    actualParsingThroughTags.removeLast();

                    //When unmarshalling, we don't have to call the next() on reader because the unmarshaller already call it
                    final Object o = unmarshaller.unmarshal(reader, elementStep ? classes.get(actualPath) : iteratorClass).getValue();
                    if (elementStep) {
                        elements.get(actualPath).accept(o);
                    }
                    if (stopProcessingStep) {
                        return o;
                    }
                } else {
                    reader.next();
                }
            } else if (reader.getEventType() == XMLStreamConstants.END_ELEMENT) {
                if (actualParsingThroughTags.getLast().equals(reader.getLocalName())) {
                    actualParsingThroughTags.removeLast();
                }
                reader.next();
            } else {
                reader.next();
            }
        }
        return null;
    }

    class XmlDataExtractorIterable<T> implements Iterable<T> {
        final XmlDataExtractorIterator it = new XmlDataExtractorIterator<>();

        @Override
        public Iterator<T> iterator() {
            return it;
        }
    }

    class XmlDataExtractorIterator<T> implements Iterator<T> {

        private Boolean hasNext = null;
        private T next = null;

        public XmlDataExtractorIterator() {
            //process until firstElement to be iterated
            hasNext();
        }

        @Override
        public boolean hasNext() {
            try {
                if (hasNext == null) {
                    next = (T) process(iteratorPath);
                    hasNext = (next != null);
                }
                return hasNext;
            } catch (JAXBException | XMLStreamException e) {
                throw new RuntimeException("Error while processing XMLStream", e);
            }
        }

        @Override
        public T next() {
            try {
                //ensure hasNext is called
                hasNext();
                return next;
            } finally {
                hasNext = null;
            }
        }
    }

    class CustomValidationHandler implements ValidationProblemHandler {

        private final ArrayList<Consumer<XmlValidationProblem>> validationProblemConsumers = new ArrayList<>();

        public void addValidationProblemConsumer(final Consumer<XmlValidationProblem> consumer) {
            validationProblemConsumers.add(consumer);
        }

        @Override
        public void reportProblem(final XMLValidationProblem problem) throws XMLValidationException {
            checkNotNull(problem);

            if (validationProblemConsumers.size() > 0) {
                final XmlValidationProblem dto = new XmlValidationProblem(problem.getLocation(),
                        problem.getMessage(), problem.getSeverity(), problem.getType());
                validationProblemConsumers.forEach(c -> c.accept(dto));
            } else {
                throw XMLValidationException.createException(problem);
            }
        }
    }
}
