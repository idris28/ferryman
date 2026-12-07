# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.8 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/kotlin/de/neusta/ncc/infrastructure/RoomRestControllerTest.kt`: recipe
- `src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt`: recipe
- `src/test/kotlin/de/neusta/ncc/infrastructure/mapper/CsvImportMapperTest.kt`: recipe

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 106 | none |
| Run / failures / errors / skipped | 106 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 5 | +34 -50 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/kotlin/de/neusta/ncc/infrastructure/mapper/CsvImportMapper.kt`
- `src/test/kotlin/de/neusta/ncc/infrastructure/RoomRestControllerTest.kt`
- `src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt`
- `src/test/kotlin/de/neusta/ncc/infrastructure/mapper/CsvImportMapperTest.kt`

## Errors left

95 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-143504-ba68`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
