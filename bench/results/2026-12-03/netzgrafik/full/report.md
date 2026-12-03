# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

The run ended **PARTIAL** on the upgrade from Spring Boot 3.5.16 to 4.2.0, and stopped because every remaining error is blocked or reported. Two errors are left, and the tests did not run after the upgrade (47 passed before). Most of the change came from the recipe, which edited 9 files (+41/−37), including `pom.xml`. Two compile errors were then fixed by moving code to Boot 4's relocated modules: the jOOQ auto-configuration import in `JooqConfig.java` and the R2DBC exclusion in `NetzgrafikEditorBackendApplication.java`. The most important check is the blocked compile error at `JsonHandler.java:81`, because zjsonpatch 0.4.16 only accepts Jackson 2 `JsonNode`. Until someone picks one of the options in the report, the test sources won't compile and none of the changes have been checked by the suite.

Worth a second look:
- In `NetzgrafikEditorBackendApplication.java`, the R2DBC exclusion was removed because the separate spring-boot-r2dbc module is absent, so adding that starter later would turn R2DBC auto-configuration back on.
- The recipe changed `pom.xml`, and because no tests ran after the upgrade, nothing has exercised those dependency changes.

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

- [ ] **COMPILE JsonHandler.java:81**: model says a person must decide: zjsonpatch 0.4.16 only accepts Jackson 2 `JsonNode`, so `JsonDiff.asJson` cannot take Jackson 3 nodes. Fixing this needs more than import changes. A person must choose one of:
  1. Upgrade zjsonpatch to a Jackson 3-compatible version, if one exists. This pom change is not allowed here.
  2. Bridge `actual`/`expected` to Jackson 2 nodes with a separate Jackson 2 mapper, which keeps Jackson 2 code.
  3. Replace zjsonpatch with a Jackson 3-compatible diff library.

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
   - Why: R2DBC auto-config now lives in the separate spring-boot-r2dbc module, which is absent. Without it the exclusion is unnecessary, and adding the starter would re-enable R2DBC.
2. **MODULE_RELOCATION** for COMPILE JooqConfig.java (model call 4, attempt 1, US$0.04)
   - Files: `src/main/java/ch/sbb/pfi/netzgrafikeditor/config/JooqConfig.java`
   - Why: Boot 4 moved jOOQ auto-configuration to the spring-boot-jooq module. The pom already has spring-boot-starter-jooq, so only the import changes.

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.03 |
| fix | 3 | US$0.15 |
| report | 1 | US$0.02 |
| **Total** | **7** | **US$0.21** |

35317 input and 3586 output tokens.

---

Run `20261203-093214-b6e5`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
