# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 42 | none |
| Run / failures / errors / skipped | 42 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 8 | +42 -14 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/java/no/nav/oebs/fullmakt/config/FullmaktSwagger.java`
- `src/main/java/no/nav/oebs/fullmakt/config/JacksonConfig.java`
- `src/main/java/no/nav/oebs/fullmakt/exception/JsonMappingException.java`
- `src/main/java/no/nav/oebs/fullmakt/exception/PlsqlException.java`
- `src/main/java/no/nav/oebs/fullmakt/exception/TechnicalPlsqlException.java`
- `src/main/java/no/nav/oebs/fullmakt/exception/UgyldigInputException.java`
- `src/main/java/no/nav/oebs/fullmakt/service/FullmaktService.java`

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261206-224535-7059`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
