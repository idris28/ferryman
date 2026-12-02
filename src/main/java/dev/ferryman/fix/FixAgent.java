package dev.ferryman.fix;

import dev.ferryman.llm.ModelReply;
import dev.ferryman.llm.ModelRequest;
import dev.ferryman.runstore.Attempt;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Asks the model for a patch with {@code prompts/fix.md}. The reply must be either one unified diff in a code
 * block plus a {@code WHY:} line, or {@code BLOCKED} with a reason. The caller sends the request, so the cost
 * budget can be checked first.
 */
public final class FixAgent {

    static final long MAX_TOKENS = 16_000;

    private static final Pattern CODE_BLOCK = Pattern.compile("(?s)```[\\w-]*[ \\t]*\\R(.*?)\\R?```");
    private static final Pattern WHY = Pattern.compile("(?m)^WHY:\\s*(.*)$");

    private final PromptTemplate template = PromptTemplate.load("fix");

    /** What the model proposed. */
    public sealed interface Proposal {

        /** A patch to verify. */
        record Patch(String diff, String why) implements Proposal {}

        /** The model says a person must decide. */
        record Blocked(String reason) implements Proposal {}

        /** Neither: cut off, refused, or not in the required format. */
        record Unusable(String reason) implements Proposal {}
    }

    public ModelRequest request(FixContext context) {
        String prompt = template.render(Map.of(
                "failure_class", context.failureClass().name(),
                "error_json", PromptValues.errorJson(context.error()),
                "class_guidance", context.failureClass().section(),
                "editable_files", PromptValues.files(context.editableFiles()),
                "pom_edit_rule", context.failureClass().pomRule(),
                "related_files", PromptValues.files(context.relatedFiles()),
                "previous_attempts", previousAttempts(context)));
        return new ModelRequest(prompt, ModelRequest.Effort.HIGH, MAX_TOKENS);
    }

    public Proposal parse(ModelReply reply) {
        if (!reply.complete()) {
            return new Proposal.Unusable("reply ended with " + reply.stopReason());
        }
        String text = reply.text().strip();
        String firstLine = text.lines().findFirst().orElse("").strip();
        if (firstLine.equals("BLOCKED")) {
            return new Proposal.Blocked(text.substring("BLOCKED".length()).strip());
        }
        Matcher block = CODE_BLOCK.matcher(text);
        boolean anyBlock = false;
        String diff = null;
        while (diff == null && block.find()) {
            anyBlock = true;
            String content = block.group(1).stripTrailing() + "\n";
            if (content.contains("--- ") && content.contains("+++ ") && content.contains("@@")) {
                diff = content;
            }
        }
        if (diff == null) {
            return new Proposal.Unusable(anyBlock ? "code block is not a unified diff" : "no diff code block in reply");
        }
        String why = Optional.of(WHY.matcher(text)).filter(Matcher::find).map(m -> m.group(1).strip()).orElse("");
        return new Proposal.Patch(diff, why);
    }

    private static String previousAttempts(FixContext context) {
        if (context.previousAttempts().isEmpty()) {
            return "(none)";
        }
        StringBuilder text = new StringBuilder();
        for (Attempt attempt : context.previousAttempts()) {
            text.append("### Attempt ").append(attempt.number()).append("\n");
            if (!attempt.diff().isEmpty()) {
                text.append("```diff\n").append(attempt.diff().stripTrailing()).append("\n```\n");
            }
            text.append("Result: ").append(attempt.outcome());
            if (!attempt.detail().isEmpty()) {
                text.append("\n").append(attempt.detail().strip());
            }
            text.append("\n\n");
        }
        return text.toString().strip();
    }
}
