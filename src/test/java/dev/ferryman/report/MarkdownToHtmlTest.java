package dev.ferryman.report;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MarkdownToHtmlTest {

    @Test
    void convertsHeadingsParagraphsAndRules() {
        assertThat(MarkdownToHtml.convert("# Title\n\nOne line\nand the next.\n\n## Part\n---\n"))
                .isEqualTo("<h1>Title</h1>\n<p>One line and the next.</p>\n<h2>Part</h2>\n<hr>\n");
    }

    @Test
    void escapesEverythingSoTextCannotAddMarkup() {
        String html = MarkdownToHtml.convert("Why: <script>alert('x')</script> & `List<String>` \"q\"");

        assertThat(html).isEqualTo("<p>Why: &lt;script&gt;alert(&#39;x&#39;)&lt;/script&gt; &amp; "
                + "<code>List&lt;String&gt;</code> &quot;q&quot;</p>\n");
    }

    @Test
    void appliesBoldAndItalicButNotInsideCodeOrSnakeCase() {
        assertThat(MarkdownToHtml.inline("**SPRING_SECURITY_7** and _not available_ and `a_b_c` and x_y_z"))
                .isEqualTo("<strong>SPRING_SECURITY_7</strong> and <em>not available</em> and <code>a_b_c</code> and x_y_z");
    }

    @Test
    void convertsTablesWithAHeaderRow() {
        assertThat(MarkdownToHtml.convert("| Step | Cost |\n|---|---|\n| fix | US$0.09 |\n"))
                .isEqualTo("<table>\n<tr><th>Step</th><th>Cost</th></tr>\n<tr><td>fix</td><td>US$0.09</td></tr>\n</table>\n");
    }

    @Test
    void convertsChecklistsWithNestedNumberedOptions() {
        String html = MarkdownToHtml.convert("- [ ] **TEST A.java:3**: decide\n  1. Keep it\n  2. Drop it\n- [x] done\n");

        assertThat(html).isEqualTo("<ul>\n"
                + "<li><input type=\"checkbox\" disabled> <strong>TEST A.java:3</strong>: decide\n"
                + "<ol>\n<li>Keep it</li>\n<li>Drop it</li>\n</ol>\n</li>\n"
                + "<li><input type=\"checkbox\" disabled checked> done</li>\n"
                + "</ul>\n");
    }

    @Test
    void convertsNumberedListsWithNestedBullets() {
        String html = MarkdownToHtml.convert("1. **A** for x\n   - Files: `a`\n   - Why: b\n2. C\n");

        assertThat(html).isEqualTo("<ol>\n<li><strong>A</strong> for x\n"
                + "<ul>\n<li>Files: <code>a</code></li>\n<li>Why: b</li>\n</ul>\n</li>\n<li>C</li>\n</ol>\n");
    }

    @Test
    void aParagraphStopsAtAList() {
        assertThat(MarkdownToHtml.convert("Read these:\n- one\n"))
                .isEqualTo("<p>Read these:</p>\n<ul>\n<li>one</li>\n</ul>\n");
    }
}
