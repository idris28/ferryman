package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HtmlReportTest {

    @Test
    void isOneSelfContainedPageWithoutScripts() {
        String html = HtmlReport.render(MarkdownReport.render(RecordedRuns.facts("security7"),
                Summary.unavailable("<script>alert(1)</script>")));

        assertThat(html).startsWith("<!doctype html>\n<html lang=\"en\">")
                .contains("<meta charset=\"utf-8\">")
                .contains("<title>Ferryman migration report</title>")
                .contains("prefers-color-scheme: dark")
                .contains("<h1>Ferryman migration report</h1>")
                .contains("&lt;script&gt;alert(1)&lt;/script&gt;")
                .doesNotContain("<script")
                .doesNotContain("src=")
                .doesNotContain("<link")
                .endsWith("</main>\n</body>\n</html>\n");
    }
}
