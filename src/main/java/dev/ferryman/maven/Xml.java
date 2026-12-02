package dev.ferryman.maven;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

/** XML helpers for pom files. Target projects are untrusted input: no DTDs, no external entities. */
public final class Xml {

    private Xml() {}

    public static DocumentBuilderFactory secureFactory() throws ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setExpandEntityReferences(false);
        factory.setNamespaceAware(true);
        return factory;
    }

    /** Parses {@code xml} and returns its root element. */
    public static Element parse(String xml) {
        try {
            return secureFactory().newDocumentBuilder()
                    .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)))
                    .getDocumentElement();
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalArgumentException("Not readable XML: " + e.getMessage(), e);
        }
    }

    /** Child elements of {@code parent} with the given local name. */
    public static List<Element> children(Element parent, String name) {
        List<Element> found = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && name.equals(element.getLocalName())) {
                found.add(element);
            }
        }
        return found;
    }

    public static List<Element> children(Element parent) {
        List<Element> found = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element) {
                found.add(element);
            }
        }
        return found;
    }

    /** Trimmed text of the first child with the given name, or empty string. */
    public static String text(Element parent, String name) {
        List<Element> found = children(parent, name);
        return found.isEmpty() ? "" : found.get(0).getTextContent().strip();
    }

    /**
     * A layout-independent form of an element: names, sorted attributes and trimmed text, without comments or
     * whitespace. Two elements that mean the same give the same string.
     */
    public static String canonical(Element element) {
        StringBuilder text = new StringBuilder("<").append(element.getLocalName());
        Map<String, String> attributes = new TreeMap<>();
        NamedNodeMap map = element.getAttributes();
        for (int i = 0; i < map.getLength(); i++) {
            Node attribute = map.item(i);
            if (!attribute.getNodeName().startsWith("xmlns") && !attribute.getNodeName().startsWith("xsi:")) {
                attributes.put(attribute.getNodeName(), attribute.getNodeValue());
            }
        }
        attributes.forEach((key, value) -> text.append(' ').append(key).append("=\"").append(value).append('"'));
        text.append('>');
        List<Element> children = children(element);
        if (children.isEmpty()) {
            text.append(element.getTextContent().strip());
        } else {
            children.forEach(child -> text.append(canonical(child)));
        }
        return text.append("</").append(element.getLocalName()).append('>').toString();
    }
}
