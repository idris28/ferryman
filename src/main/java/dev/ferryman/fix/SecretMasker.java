package dev.ferryman.fix;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Replaces secrets with {@value #PLACEHOLDER} before anything is sent to the model.
 *
 * <ul>
 *   <li>{@code .properties}, {@code .yml}/{@code .yaml} and {@code .xml}: the value of every key or element whose
 *       name contains password, secret, token or key. {@code ${...}} references are not secrets and stay.</li>
 *   <li>Every file and the whole prompt: values that look like credentials - Anthropic/OpenAI, AWS, GitHub,
 *       Slack and Google keys, JWTs, private key blocks, {@code user:password@} in URLs, and quoted string
 *       literals assigned to names like {@code password} or {@code apiKey}.</li>
 * </ul>
 *
 * A patch that contains the placeholder would write it into the code, so such patches are refused.
 */
public final class SecretMasker {

    public static final String PLACEHOLDER = "<MASKED_SECRET>";

    /** Masked text and how many values were replaced. */
    public record Masked(String text, int count) {}

    private static final Pattern SECRET_KEY = Pattern.compile("(?i).*(password|passwd|secret|token|key).*");

    private static final Pattern PROPERTY = Pattern.compile("^(\\s*)([^#!\\s=:][^=:]*?)(\\s*[=:]\\s*)(.*)$");
    private static final Pattern YAML = Pattern.compile("^(\\s*(?:-\\s+)?)([\\w.\\-\"']+)(\\s*:\\s+)(.+?)\\s*$");
    private static final Pattern XML_ELEMENT = Pattern.compile("<([\\w.\\-]+)>([^<]+)</\\1>");

    private static final List<Pattern> TOKENS = List.of(
            Pattern.compile("-----BEGIN [A-Z ]*PRIVATE KEY-----.*?-----END [A-Z ]*PRIVATE KEY-----", Pattern.DOTALL),
            Pattern.compile("\\bsk-ant-[A-Za-z0-9_\\-]{16,}"),
            Pattern.compile("\\bsk-(?:proj-)?[A-Za-z0-9_\\-]{20,}"),
            Pattern.compile("\\b(?:AKIA|ASIA)[0-9A-Z]{16}\\b"),
            Pattern.compile("\\bgh[pousr]_[A-Za-z0-9]{30,}\\b"),
            Pattern.compile("\\bgithub_pat_[A-Za-z0-9_]{20,}\\b"),
            Pattern.compile("\\bxox[baprs]-[A-Za-z0-9\\-]{10,}"),
            Pattern.compile("\\bAIza[0-9A-Za-z_\\-]{35}\\b"),
            Pattern.compile("\\beyJ[A-Za-z0-9_\\-]{8,}\\.[A-Za-z0-9_\\-]{8,}\\.[A-Za-z0-9_\\-]{8,}"));

    /** {@code jdbc:postgresql://user:pass@host} - only the password part is masked. */
    private static final Pattern URL_CREDENTIALS =
            Pattern.compile("(\\b[a-z][a-z0-9+.\\-]*://[^\\s:/@\"']+:)([^\\s@/\"']+)@");
    /** {@code apiKey = "..."}, {@code "password": "..."} in code and JSON. */
    private static final Pattern QUOTED_ASSIGNMENT = Pattern.compile(
            "(?i)(\\b[\\w.\\-]*(?:password|passwd|secret|token|api[_-]?key|access[_-]?key|private[_-]?key)[\\w.\\-]*\"?\\s*[=:]\\s*\")([^\"]+)(\")");

    /** Masks a file by its format, then masks credential-looking values anywhere in it. */
    public Masked maskFile(String path, String content) {
        String name = path.toLowerCase();
        Masked byFormat;
        if (name.endsWith(".properties")) {
            byFormat = maskLines(content, PROPERTY);
        } else if (name.endsWith(".yml") || name.endsWith(".yaml")) {
            byFormat = maskLines(content, YAML);
        } else if (name.endsWith(".xml")) {
            byFormat = maskXml(content);
        } else {
            byFormat = new Masked(content, 0);
        }
        Masked generic = maskText(byFormat.text());
        return new Masked(generic.text(), byFormat.count() + generic.count());
    }

    /** Masks credential-looking values in any text, e.g. a whole prompt with build logs in it. */
    public Masked maskText(String text) {
        int[] count = {0};
        String result = text;
        for (Pattern token : TOKENS) {
            result = token.matcher(result).replaceAll(match -> {
                count[0]++;
                return Matcher.quoteReplacement(PLACEHOLDER);
            });
        }
        result = URL_CREDENTIALS.matcher(result).replaceAll(match -> {
            if (match.group(2).equals(PLACEHOLDER)) {
                return Matcher.quoteReplacement(match.group());
            }
            count[0]++;
            return Matcher.quoteReplacement(match.group(1) + PLACEHOLDER + "@");
        });
        result = QUOTED_ASSIGNMENT.matcher(result).replaceAll(match -> {
            if (!isSecretValue(match.group(2))) {
                return Matcher.quoteReplacement(match.group());
            }
            count[0]++;
            return Matcher.quoteReplacement(match.group(1) + PLACEHOLDER + match.group(3));
        });
        return new Masked(result, count[0]);
    }

    private static Masked maskLines(String content, Pattern line) {
        List<String> out = new ArrayList<>();
        int count = 0;
        for (String text : content.split("\n", -1)) {
            Matcher matcher = line.matcher(text);
            if (matcher.matches() && SECRET_KEY.matcher(matcher.group(2)).matches() && isSecretValue(matcher.group(4))) {
                out.add(matcher.group(1) + matcher.group(2) + matcher.group(3) + PLACEHOLDER);
                count++;
            } else {
                out.add(text);
            }
        }
        return new Masked(String.join("\n", out), count);
    }

    private static Masked maskXml(String content) {
        int[] count = {0};
        String result = XML_ELEMENT.matcher(content).replaceAll(match -> {
            if (!SECRET_KEY.matcher(match.group(1)).matches() || !isSecretValue(match.group(2))) {
                return Matcher.quoteReplacement(match.group());
            }
            count[0]++;
            return Matcher.quoteReplacement("<" + match.group(1) + ">" + PLACEHOLDER + "</" + match.group(1) + ">");
        });
        return new Masked(result, count[0]);
    }

    /** Empty values, {@code ${...}} references, YAML block markers and placeholders are not secrets. */
    private static boolean isSecretValue(String value) {
        String trimmed = value.strip().replaceAll("^[\"']|[\"']$", "");
        return !trimmed.isEmpty()
                && !trimmed.startsWith("${")
                && !trimmed.equals("|")
                && !trimmed.equals(">")
                && !trimmed.equals(PLACEHOLDER);
    }
}
