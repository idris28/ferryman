# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This run ended PARTIAL on the upgrade from Spring Boot 3.5.16 to 4.2.0, and it stopped because every remaining error is blocked or reported. After the run, 84 tests executed, with 6 failures and 12 errors, compared with 99 executed and none failing before. The main change is the recipe's update across 14 files. On top of that, two patches were kept: an explicit Janino 3.1.12 version in `pom.xml`, because the Boot 4 BOM no longer manages it, and the relocated `EnvironmentPostProcessor` import in `LocalPropertyEnvironmentPostProcessor.java`. The most important thing to check is the `<netty.version>` pin in `pom.xml`. The model found that removing it fixes the `WebClientJavaArchiveRepository` test errors, but the change was not kept. Removing it exposes a `NotAMockException` at `LauncherSteps.java:26`, which the run was not allowed to edit, so a person has to decide how to proceed. The run used 11 model calls costing US$0.58.

Worth a second look:
- TestGuard flagged that the recipe removed or changed checks in `GpgServiceImplTest.java` (the `doNothing().when(keyVerifier).verify(...)` stub) and `LatestVersionParserTest.java` (the `assertNull` for an unknown environment).
- The executed test count dropped from 99 to 84, and the report does not account for the 15 tests that no longer run.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe, patch (call 2, DEPENDENCY_VERSION)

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

- [ ] **TEST WebClientJavaArchiveRepositoryTest.java:95**: model says a person must decide: The correct fix is removing `<netty.version>` so Boot 4.2's BOM picks Netty 4.2 (attempt 6). That got past this error. The cucumber `NotAMockException` failures at `LauncherSteps.java:26` are most likely a separate issue that only appeared once surefire passed. A person must choose: accept attempt 6 and fix `LauncherSteps.java` separately (that file must be made editable), or allow broader edits.
- [ ] **TEST WebClientJavaArchiveRepository.java:78**: model says a person must decide: Removing the `<netty.version>` pin (attempt 9) fixes this error, and it cannot be repeated. It exposes an unrelated `NotAMockException` at `LauncherSteps.java:26`, which I may not edit. Options:
  1. Accept attempt 9 and treat `LauncherSteps` as a separate error.
  2. Allow editing `LauncherSteps.java` (for example, its mock declaration such as `@MockBean` → `@MockitoBean`).

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 99 | 84 |
| Run / failures / errors / skipped | 100 / 0 / 0 / 1 | 84 / 6 / 12 / 0 |

**18 tests fail after the upgrade.**

**Fewer tests ran after the upgrade than before.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 14 | +110 -73 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: DEPENDENCY_VERSION (1 patch) | 1 | +2 -0 |
| Fix loop: MODULE_RELOCATION (1 patch) | 1 | +1 -1 |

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

### Kept patches

1. **DEPENDENCY_VERSION** for DEPENDENCY pom.xml (model call 2, attempt 1, US$0.04)
   - Files: `pom.xml`
   - Why: The Spring Boot 4 BOM no longer manages Janino, so both Janino artifacts get an explicit 3.1.12 version.
2. **MODULE_RELOCATION** for COMPILE LocalPropertyEnvironmentPostProcessor.java (model call 4, attempt 1, US$0.05)
   - Files: `src/main/java/no/difi/move/kosmos/config/LocalPropertyEnvironmentPostProcessor.java`
   - Why: Boot 4 moved EnvironmentPostProcessor to `org.springframework.boot` in core spring-boot. The `env` alias is gone. No starter needed. Update any spring.factories key too.

## Errors left

18 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 4 | US$0.07 |
| fix | 7 | US$0.52 |
| report | 1 | US$0.02 |
| **Total** | **12** | **US$0.61** |

125208 input and 5318 output tokens.

---

Run `20261207-115218-1fa4`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
