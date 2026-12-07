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

- `src/test/java/no/difi/move/kosmos/action/application/ValidateActionTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/difi/move/kosmos/cucumber/AllowlistSteps.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/difi/move/kosmos/cucumber/BlocklistSteps.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/difi/move/kosmos/cucumber/CucumberStepsConfiguration.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/difi/move/kosmos/repo/WebClientJavaArchiveRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/difi/move/kosmos/service/actuator/WebClientActuatorClientTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/difi/move/kosmos/service/codesigner/GpgServiceImplTest.java`: recipe; TestGuard: removes or changes a check: doNothing().when(keyVerifier).verify(any(T.class));
- `src/test/java/no/difi/move/kosmos/service/config/LatestVersionParserTest.java`: recipe; TestGuard: removes or changes a check: assertNull("Expected unknown environment to return null", unknown);
- `src/test/java/no/difi/move/kosmos/service/config/RefreshServiceImplManualIT.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 99 | none |
| Run / failures / errors / skipped | 100 / 0 / 0 / 1 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 14 | +110 -73 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/java/no/difi/move/kosmos/config/KosmosProperties.java`
- `src/main/java/no/difi/move/kosmos/repo/KosmosDirectoryJavaArchiveRepository.java`
- `src/main/java/no/difi/move/kosmos/service/config/RefreshServiceImpl.java`
- `src/main/resources/application.properties`
- `src/test/java/no/difi/move/kosmos/action/application/ValidateActionTest.java`
- `src/test/java/no/difi/move/kosmos/cucumber/AllowlistSteps.java`
- `src/test/java/no/difi/move/kosmos/cucumber/BlocklistSteps.java`
- `src/test/java/no/difi/move/kosmos/cucumber/CucumberStepsConfiguration.java`
- `src/test/java/no/difi/move/kosmos/repo/WebClientJavaArchiveRepositoryTest.java`
- `src/test/java/no/difi/move/kosmos/service/actuator/WebClientActuatorClientTest.java`
- `src/test/java/no/difi/move/kosmos/service/codesigner/GpgServiceImplTest.java`
- `src/test/java/no/difi/move/kosmos/service/config/LatestVersionParserTest.java`
- `src/test/java/no/difi/move/kosmos/service/config/RefreshServiceImplManualIT.java`

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-134432-8d35`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
