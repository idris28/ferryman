# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This upgrade from Spring Boot 3.5.16 to 4.2.0 ended PARTIAL: the run stopped because every remaining error is blocked or reported, and 12 test errors remain where there were none before. Most of the change comes from the recipe, which touched 14 files. On top of that, three model patches were kept. Two edit pom.xml: one pins explicit versions for janino and commons-compiler, and the other removes the `netty.version` pin so the Boot 4.2 BOM picks a compatible Netty. The third moves the `EnvironmentPostProcessor` import in LocalPropertyEnvironmentPostProcessor.java. The most important check is the blocked failure at LauncherSteps.java:26. The model believes the recipe turned `@SpyBean` into `@MockitoSpyBean` on a `@Configuration` class in the Cucumber setup, where that annotation is silently ignored, so the injected bean is not a spy. This has not been confirmed, because the class was outside the editable list.

Worth a second look:
- TestGuard flagged that the recipe removed or changed a check in GpgServiceImplTest.java (`doNothing().when(keyVerifier).verify(...)`) and one in LatestVersionParserTest.java (`assertNull("Expected unknown environment to return null", unknown)`).
- The Netty change in pom.xml is a main-build fix made to get WebClientJavaArchiveRepositoryTest.java passing, so it affects the runtime dependency set and not only the tests.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe, patch (call 2, DEPENDENCY_VERSION), patch (call 6, BUILD_CONFIG)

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

### Main code changed to fix a test failure

A test failed and main code was changed to make it pass. Check the test was wrong to fail.

- `pom.xml`: patch (call 6, BUILD_CONFIG)

## Decisions for you

- [ ] **TEST LauncherSteps.java:26**: model says a person must decide: The spy is declared in the Cucumber Spring configuration class, which is not in the editable list. The recipe probably turned `@SpyBean` into `@MockitoSpyBean` there. That annotation is silently ignored on `@Configuration` classes, so the injected bean is not a spy. Options:
  1. Allow editing that class and move `@MockitoSpyBean` onto the `@CucumberContextConfiguration` class.
  2. Declare the spy through a `@Bean` method using `Mockito.spy`.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 99 | 99 |
| Run / failures / errors / skipped | 100 / 0 / 0 / 1 | 100 / 0 / 12 / 1 |

**12 tests fail after the upgrade.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 14 | +110 -73 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: DEPENDENCY_VERSION (1 patch) | 1 | +2 -0 |
| Fix loop: MODULE_RELOCATION (1 patch) | 1 | +1 -1 |
| Fix loop: BUILD_CONFIG (1 patch) | 1 | +0 -1 |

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
   - Why: Spring Boot 4 BOM no longer manages Janino. Pinning matching explicit versions on commons-compiler and janino fixes both missing-version errors.
2. **MODULE_RELOCATION** for COMPILE LocalPropertyEnvironmentPostProcessor.java (model call 4, attempt 1, US$0.05)
   - Files: `src/main/java/no/difi/move/kosmos/config/LocalPropertyEnvironmentPostProcessor.java`
   - Why: Boot 4 moved EnvironmentPostProcessor to `org.springframework.boot` in the core spring-boot jar. The method signature is unchanged, so no starter is needed.
3. **BUILD_CONFIG** for TEST WebClientJavaArchiveRepositoryTest.java (model call 6, attempt 1, US$0.07)
   - Files: `pom.xml`
   - Why: The pinned Netty 4.1 lacks `MultiThreadIoEventLoopGroup`, which Reactor Netty needs. Removing `netty.version` lets the Spring Boot 4.2 BOM choose a compatible Netty.
   - Note: made to fix a test failure

## Errors left

12 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 4 | US$0.07 |
| fix | 4 | US$0.24 |
| report | 1 | US$0.02 |
| **Total** | **9** | **US$0.33** |

60529 input and 4345 output tokens.

---

Run `20261207-134506-0876`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
