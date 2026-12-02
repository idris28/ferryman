Write the summary at the top of a migration report for the engineer who will review and
merge this upgrade. The report below the summary already lists what changed, the files to
look at closely, the decisions for a person (blocked items with their options), the tests
and the model calls. Don't repeat those lists.

## Run data (JSON)
{{run_summary}}
<!-- outcome (GREEN | PARTIAL | BLOCKED), from/to Spring Boot versions, recipe stats,
     kept patches with their class and WHY line, blocked items with options,
     environment issues, tests before/after, files to look at closely (with TestGuard
     results for test files the recipe changed), model calls and cost -->

## Write
3 to 5 sentences of plain English prose, in this order:
1. The outcome: GREEN, PARTIAL or BLOCKED, the versions, and why the run stopped.
2. The main change.
3. The most important thing for the reviewer to check, and why.

Then, only if needed, at most 2 bullets under the line "Worth a second look:", each one
sentence.

## Rules
- Never write a list of decisions or a checklist ("- [ ]"). The report has its own.
- No headings. No "What changed" or "Look closely" lists.
- Use only facts in the run data. Don't guess about behaviour the tests didn't cover.
- Name files and classes exactly as given.
- Write money as US$, e.g. US$0.13.
- Don't praise the result or the tool.
