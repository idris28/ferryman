# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

The upgrade from Spring Boot 3.5.16 to 4.2.0 ended PARTIAL: the run stopped because every remaining error is blocked or reported, with 2 errors left and no test run after the upgrade (47 tests passed before it). The main change is a recipe pass over 9 files, including `pom.xml`, plus two kept model fixes that point `NetzgrafikEditorBackendApplication.java` and `JooqConfig.java` at the relocated Boot 4 auto-config packages for R2DBC and jOOQ. The most important thing to check is the blocked compile error at `JsonHandler.java:81`. zjsonpatch only accepts Jackson 2 types, so a person has to choose how that call site handles the Jackson 3 move before the test suite can compile and run at all.

Worth a second look:
- `NetzgrafikEditorBackendApplication.java` now excludes the R2DBC auto-config by `excludeName` instead of by class, so a typo there would fail silently rather than at compile time.
- `pom.xml` was rewritten by the recipe, and with no post-upgrade test results, its dependency changes are unverified.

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
   - Why: R2DBC auto-config moved to `org.springframework.boot.r2dbc.autoconfigure`. `excludeName` keeps the exclusion without adding an unused R2DBC starter.
2. **MODULE_RELOCATION** for COMPILE JooqConfig.java (model call 4, attempt 1, US$0.04)
   - Files: `src/main/java/ch/sbb/pfi/netzgrafikeditor/config/JooqConfig.java`
   - Why: Boot 4 moved jOOQ auto-config to `org.springframework.boot.jooq.autoconfigure`. `spring-boot-starter-jooq` is already declared, so no new starter is needed.

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.03 |
| fix | 2 | US$0.10 |
| report | 1 | US$0.02 |
| **Total** | **6** | **US$0.15** |

24827 input and 2330 output tokens.

---

Run `20261207-133541-c551`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
