# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.13 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/murraco/exception/GlobalExceptionHandlerController.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/murraco/controller/UserControllerTest.java`: recipe; TestGuard: removes or changes a check: assertTrue(tokens.get("accessToken").asText().length() > 20, "Expected a JWT access token");

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 14 | none |
| Run / failures / errors / skipped | 14 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 4 | +49 -27 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/java/murraco/exception/CustomException.java`
- `src/main/java/murraco/exception/GlobalExceptionHandlerController.java`
- `src/test/java/murraco/controller/UserControllerTest.java`

## Errors left

3 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-131853-a8f3`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
