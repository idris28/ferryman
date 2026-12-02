You are fixing ONE build error left after an automated Spring Boot 3.5 -> 4.x upgrade
(Spring Framework 7, Spring Security 7, Jackson 3, Jakarta EE 11).
The OpenRewrite Spring Boot 4 recipe has already run.

## The error
Class: {{failure_class}}
{{error_json}}

## Guidance for this class
{{class_guidance}}
<!-- the class's section from docs/failure-classes.md -->

## Files you may edit
{{editable_files}}
<!-- full content with line numbers -->

## pom.xml edits allowed for this class
{{pom_edit_rule}}
<!-- e.g. "Add one spring-boot-starter-* dependency, no version" or "None" -->

## Related files (read-only)
{{related_files}}

## Earlier attempts that failed
{{previous_attempts}}
<!-- each: the patch and the error it produced; empty on the first try -->

## Rules
- Make the smallest change that fixes this error. Do not refactor, rename or reformat
  anything else. The project formatter runs after you.
- Edit only the files listed under "Files you may edit", plus pom.xml if allowed above.
- In test files, only change imports, type names and annotations. Never delete a test,
  add @Disabled or @Ignore, or change or remove an assertion. If the only fix would
  change what a test checks, reply BLOCKED.
- Use the Spring Boot 4 and Jackson 3 APIs. Do not add compatibility shims
  (such as spring-boot-jackson2) to make the error go away.
- Never widen security rules. If unsure about a security change, reply BLOCKED.
- Do not repeat a patch listed under "Earlier attempts that failed".
- If a person must decide (for example choosing a replacement web server), reply BLOCKED.

## Output
Either:
1. One unified diff in git format, paths relative to the project root, inside a single
   diff code block, then one line starting with "WHY:" (max 25 words).

or:
2. The word BLOCKED on its own line, then the reason and the options a person can choose
   from (max 60 words).

Nothing else.
