package dev.ferryman.process;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.PrintWriter;
import java.io.StringWriter;
import org.junit.jupiter.api.Test;

class HomeFolderTest {

    private static final String HOME = "/Users/ann";

    @Test
    void writesTheHomeFolderAsTilde() {
        assertThat(HomeFolder.shorten("Report: /Users/ann/.ferryman/runs/x/report.md", HOME))
                .isEqualTo("Report: ~/.ferryman/runs/x/report.md");
        assertThat(HomeFolder.shorten("in /Users/ann", HOME)).isEqualTo("in ~");
        assertThat(HomeFolder.shorten("'/Users/ann/My Drive/app': not a git repository", HOME))
                .isEqualTo("'~/My Drive/app': not a git repository");
        assertThat(HomeFolder.shorten("/Users/ann/a and /Users/ann/b", HOME)).isEqualTo("~/a and ~/b");
    }

    @Test
    void replacesOnlyAWholePathPart() {
        assertThat(HomeFolder.shorten("/Users/anne/x", HOME)).isEqualTo("/Users/anne/x");
        assertThat(HomeFolder.shorten("/Users/ann.old/x", HOME)).isEqualTo("/Users/ann.old/x");
        assertThat(HomeFolder.shorten("/Users/ann-2/x", HOME)).isEqualTo("/Users/ann-2/x");
    }

    @Test
    void leavesOtherTextAlone() {
        assertThat(HomeFolder.shorten("/work/src/A.java", HOME)).isEqualTo("/work/src/A.java");
        assertThat(HomeFolder.shorten("/Users/ann/x", "")).isEqualTo("/Users/ann/x");
        assertThat(HomeFolder.shorten("/Users/ann/x", "/")).isEqualTo("/Users/ann/x");
        assertThat(HomeFolder.shorten(null, HOME)).isNull();
        assertThat(HomeFolder.shorten("/Users/ann/x", "/Users/ann/")).isEqualTo("~/x");
    }

    @Test
    void theWriterShortensEverythingWrittenThroughIt() {
        String home = System.getProperty("user.home");
        StringWriter text = new StringWriter();
        PrintWriter out = HomeFolder.shortening(new PrintWriter(text));

        out.println("Project: " + home + "/app");
        out.printf("Report: %s%n", home + "/.ferryman/runs/x/report.md");
        out.print((home + "/chars").toCharArray());
        out.flush();

        assertThat(text.toString()).isEqualTo(
                "Project: ~/app" + System.lineSeparator()
                        + "Report: ~/.ferryman/runs/x/report.md" + System.lineSeparator()
                        + "~/chars");
    }
}
