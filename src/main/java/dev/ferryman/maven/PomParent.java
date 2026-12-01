package dev.ferryman.maven;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;

/** The {@code <parent>} of a pom.xml, read without running Maven. */
public record PomParent(String groupId, String artifactId, String version) {

    public static final String SPRING_BOOT_GROUP = "org.springframework.boot";
    public static final String SPRING_BOOT_STARTER_PARENT = "spring-boot-starter-parent";

    public PomParent {
        Objects.requireNonNull(groupId, "groupId");
        Objects.requireNonNull(artifactId, "artifactId");
        Objects.requireNonNull(version, "version");
    }

    /** Reads the parent of {@code pom}; empty when the pom has no (complete) parent. */
    public static Optional<PomParent> read(Path pom) {
        try (InputStream in = Files.newInputStream(pom)) {
            Element project = factory().newDocumentBuilder().parse(in).getDocumentElement();
            Element parent = child(project, "parent");
            if (parent == null) {
                return Optional.empty();
            }
            String groupId = text(parent, "groupId");
            String artifactId = text(parent, "artifactId");
            String version = text(parent, "version");
            if (groupId == null || artifactId == null || version == null) {
                return Optional.empty();
            }
            return Optional.of(new PomParent(groupId, artifactId, version));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } catch (ParserConfigurationException | SAXException e) {
            throw new IllegalArgumentException("Could not read " + pom + ": " + e.getMessage(), e);
        }
    }

    public boolean isSpringBootStarterParent() {
        return groupId.equals(SPRING_BOOT_GROUP) && artifactId.equals(SPRING_BOOT_STARTER_PARENT);
    }

    /** {@code groupId:artifactId:version} */
    public String coordinates() {
        return groupId + ":" + artifactId + ":" + version;
    }

    private static DocumentBuilderFactory factory() throws ParserConfigurationException {
        // Target projects are untrusted input: no DTDs, no external entities.
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        factory.setExpandEntityReferences(false);
        factory.setNamespaceAware(true);
        return factory;
    }

    private static Element child(Element parent, String name) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && name.equals(element.getLocalName())) {
                return element;
            }
        }
        return null;
    }

    private static String text(Element parent, String name) {
        Element element = child(parent, name);
        if (element == null) {
            return null;
        }
        String text = element.getTextContent().strip();
        return text.isEmpty() ? null : text;
    }
}
