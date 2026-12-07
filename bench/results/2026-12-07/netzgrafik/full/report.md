# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This run is PARTIAL: the upgrade from Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` stopped because every remaining error is blocked or reported, and 2 errors are still left. Most of the change came from the recipe, which edited 9 files (41 lines added, 37 deleted). Two compile fixes for relocated modules were also kept: one in `NetzgrafikEditorBackendApplication.java` excludes the R2DBC auto-config by its new class name, and one in `JooqConfig.java` imports `DefaultConfigurationCustomizer` from `org.springframework.boot.jooq.autoconfigure`. The most important thing to check is the blocked compile error at `JsonHandler.java:81`, because zjsonpatch only accepts Jackson 2 types and needs a person to decide how to resolve it. Until that is fixed, the project doesn't compile and the test suite (47 tests passing before the upgrade) has no result after it.

Worth a second look:
- The run reports 2 errors left but lists only one blocked item, so check the rest of the report for the second error.
- `pom.xml` was changed by the recipe alone, so its dependency changes haven't been checked by a passing build.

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

- [ ] **COMPILE JsonHandler.java:81**: JACKSON2_ONLY_LIBRARY needs a person to decide: zjsonpatch only accepts Jackson 2 types, so this call can't move to Jackson 3. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library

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
| Fix loop: MODULE_RELOCATION (2 patches) | 2 | +2 -3 |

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

### Kept patches

1. **MODULE_RELOCATION** for COMPILE NetzgrafikEditorBackendApplication.java (model call 2, attempt 1, US$0.06)
   - Files: `src/main/java/ch/sbb/pfi/netzgrafikeditor/NetzgrafikEditorBackendApplication.java`
   - Why: R2DBC auto-config moved to the optional spring-boot-r2dbc module. Excluding it by its new class name keeps the exclusion without adding an R2DBC starter the app doesn't use.
2. **MODULE_RELOCATION** for COMPILE JooqConfig.java (model call 4, attempt 1, US$0.04)
   - Files: `src/main/java/ch/sbb/pfi/netzgrafikeditor/config/JooqConfig.java`
   - Why: Boot 4 moved DefaultConfigurationCustomizer to `org.springframework.boot.jooq.autoconfigure`; spring-boot-starter-jooq is already declared, so no pom change.

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.03 |
| fix | 2 | US$0.10 |
| report | 1 | US$0.02 |
| **Total** | **6** | **US$0.15** |

24828 input and 2673 output tokens.

---

Run `20261207-114238-b607`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
