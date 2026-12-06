You classify ONE Java or Kotlin build error from a Spring Boot 3.5 -> 4.x upgrade.
The OpenRewrite Spring Boot 4 recipe has already run.

## Failure classes
{{failure_classes}}
<!-- class name + its "Signals" list, from docs/failure-classes.md -->

## The error
{{error_json}}
<!-- BuildError: kind, file, line, column, symbol, message, rawExcerpt -->

## Source lines around the error
{{source_excerpt}}

## Did this test or file also fail on the baseline (before the upgrade)?
{{failed_on_baseline}}
<!-- "yes", "no" or "not a test" -->

## Rules
- Pick exactly one class name from the list, or UNKNOWN.
- If it also failed on the baseline, the answer is ENVIRONMENT.
- Never invent a new class name.

## Output
JSON only, no other text:
{"class": "<CLASS_NAME or UNKNOWN>", "confidence": <0.0-1.0>, "reason": "<max 20 words>"}
