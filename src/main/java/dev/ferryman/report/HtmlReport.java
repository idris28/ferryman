package dev.ferryman.report;

/**
 * {@code report.html}: the Markdown report as one self-contained page (inline CSS, no scripts, no external files),
 * readable in light and dark mode.
 */
public final class HtmlReport {

    private static final String STYLE = """
            :root { color-scheme: light dark; --fg: #1f2328; --muted: #59636e; --bg: #ffffff; --line: #d1d9e0;
              --code: #f6f8fa; --accent: #0969da; }
            @media (prefers-color-scheme: dark) {
              :root { --fg: #e6edf3; --muted: #9198a1; --bg: #0d1117; --line: #3d444d; --code: #151b23;
                --accent: #4493f8; } }
            body { margin: 0; background: var(--bg); color: var(--fg);
              font: 16px/1.55 -apple-system, BlinkMacSystemFont, "Segoe UI", Helvetica, Arial, sans-serif; }
            main { max-width: 860px; margin: 0 auto; padding: 32px 16px 64px; }
            h1 { font-size: 1.8em; margin: 0 0 16px; }
            h2 { font-size: 1.3em; margin: 32px 0 12px; padding-bottom: 6px; border-bottom: 1px solid var(--line); }
            h3 { font-size: 1.05em; margin: 20px 0 8px; }
            code { background: var(--code); padding: 1px 5px; border-radius: 4px; font-size: 0.9em;
              font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace; overflow-wrap: anywhere; }
            table { border-collapse: collapse; margin: 8px 0 16px; display: block; overflow-x: auto; }
            th, td { border: 1px solid var(--line); padding: 6px 12px; text-align: left; vertical-align: top; }
            th { background: var(--code); }
            ul, ol { padding-left: 24px; }
            li { margin: 4px 0; }
            hr { border: 0; border-top: 1px solid var(--line); margin: 32px 0 16px; }
            em { color: var(--muted); }
            """;

    private HtmlReport() {}

    public static String render(String markdownReport) {
        return "<!doctype html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">\n"
                + "<title>Ferryman migration report</title>\n<style>\n" + STYLE + "</style>\n</head>\n<body>\n<main>\n"
                + MarkdownToHtml.convert(markdownReport)
                + "</main>\n</body>\n</html>\n";
    }
}
