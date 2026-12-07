# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/kotlin/com/eventr/config/UserFixtureTest.kt`: recipe
- `src/test/kotlin/com/eventr/controller/FileUploadControllerTest.kt`: recipe
- `src/test/resources/application-test.yml`: recipe

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 104 | none |
| Run / failures / errors / skipped | 104 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 7 | +137 -143 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/kotlin/com/eventr/config/FixtureDataLoader.kt`
- `src/main/kotlin/com/eventr/controller/FileUploadController.kt`
- `src/main/resources/application-prod.properties`
- `src/test/kotlin/com/eventr/config/UserFixtureTest.kt`
- `src/test/kotlin/com/eventr/controller/FileUploadControllerTest.kt`
- `src/test/resources/application-test.yml`

## Errors left

4 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-143452-a15d`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
