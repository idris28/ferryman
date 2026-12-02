package dev.ferryman.maven;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;

class XmlTest {

    @Test
    void canonicalFormIgnoresLayoutAndComments() {
        Element a = Xml.parse("<a x=\"1\" y=\"2\">\n  <!-- c -->\n  <b> text </b>\n</a>");
        Element b = Xml.parse("<a y=\"2\" x=\"1\"><b>text</b></a>");

        assertThat(Xml.canonical(a)).isEqualTo(Xml.canonical(b)).isEqualTo("<a x=\"1\" y=\"2\"><b>text</b></a>");
    }

    @Test
    void findsChildrenAndText() {
        Element project = Xml.parse("<project><parent><version> 3.5.6 </version></parent><parent/></project>");

        assertThat(Xml.children(project, "parent")).hasSize(2);
        assertThat(Xml.text(Xml.children(project, "parent").get(0), "version")).isEqualTo("3.5.6");
        assertThat(Xml.text(project, "missing")).isEmpty();
    }

    @Test
    void refusesDoctypes() {
        assertThatThrownBy(() -> Xml.parse("<!DOCTYPE p [<!ENTITY x SYSTEM \"file:///etc/passwd\">]><p>&x;</p>"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
