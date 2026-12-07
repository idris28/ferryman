# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/ch/sbb/pfi/netzgrafikeditor/integrationtest/helper/JsonHandler.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ch/sbb/pfi/netzgrafikeditor/integrationtest/setup/H2FlywayTestDatabaseInitializer.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ch/sbb/pfi/netzgrafikeditor/integrationtest/setup/IntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 47 | none |
| Run / failures / errors / skipped | 47 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 9 | +41 -37 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `lombok.config`
- `pom.xml`
- `src/main/java/ch/sbb/pfi/netzgrafikeditor/api/common/RestResponseEntityExceptionHandler.java`
- `src/main/java/ch/sbb/pfi/netzgrafikeditor/api/version/VersionController.java`
- `src/main/java/ch/sbb/pfi/netzgrafikeditor/api/version/VersionService.java`
- `src/main/java/ch/sbb/pfi/netzgrafikeditor/config/GzipRequestFilter.java`
- `src/test/java/ch/sbb/pfi/netzgrafikeditor/integrationtest/helper/JsonHandler.java`
- `src/test/java/ch/sbb/pfi/netzgrafikeditor/integrationtest/setup/H2FlywayTestDatabaseInitializer.java`
- `src/test/java/ch/sbb/pfi/netzgrafikeditor/integrationtest/setup/IntegrationTest.java`

## Errors left

4 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-114207-c944`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
