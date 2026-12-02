Write the summary section of a migration report for the engineer who will review and
merge this upgrade.

## Run data (JSON)
{{run_summary}}
<!-- outcome (GREEN | PARTIAL | BLOCKED), from/to Spring Boot versions, recipe stats,
     kept patches with their class and WHY line, blocked items with options,
     environment issues, tests before/after, files changed, model calls and cost -->

## Write
Plain English, max 250 words, in this order:
1. Outcome in one sentence: GREEN, PARTIAL or BLOCKED, the versions, and why.
2. What changed, grouped by class (recipe, formatter, MODULE_RELOCATION, JACKSON_3, ...),
   one line each with file counts.
3. Decisions a person must make, as a checklist ("- [ ] ...").
4. Environment issues found (not code problems), if any.
5. What the reviewer should look at closely and why: security changes, pom.xml changes,
   any test file touched.

## Rules
- Use only facts in the run data. Don't guess about behaviour the tests didn't cover.
- Name files and classes exactly as given.
- Don't praise the result or the tool.
