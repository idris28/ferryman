# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This run is **PARTIAL**. It upgraded Spring Boot from 3.5.16 to 4.2.0 on branch `ferryman/boot4` and stopped because every remaining error is blocked or reported. Before the upgrade, 100 tests ran with no failures. After it, 84 ran with 6 failures and 12 errors, so 18 errors are left.

Most of the work came from the recipe, which changed 14 files. Two model fixes were kept on top of that:
- Explicit Janino versions in `pom.xml`, because the Boot 4 BOM no longer manages Janino.
- The relocated `EnvironmentPostProcessor` import in `LocalPropertyEnvironmentPostProcessor.java`.

The most important thing to check is the `netty.version=4.1.137.Final` property in `pom.xml`. It pins Netty 4.1, but Boot 4's Reactor Netty needs Netty 4.2. This blocks `WebClientJavaArchiveRepository` and its test, and it cannot be fixed without a build edit that this run was not allowed to make. The model's 10 calls cost US$0.45 in total.

Worth a second look:
- TestGuard flagged that the recipe removed or changed checks in `GpgServiceImplTest.java` (the `keyVerifier.verify` stub) and `LatestVersionParserTest.java` (the `assertNull` on an unknown environment).
- Any `spring.factories` entry that registers `LocalPropertyEnvironmentPostProcessor` may still use the old `EnvironmentPostProcessor` key, and this run did not change it.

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

- [ ] **TEST WebClientJavaArchiveRepositoryTest.java:95**: model says a person must decide: The `netty.version=4.1.137.Final` property forces Netty 4.1. Boot 4's reactor-netty needs Netty 4.2 (`MultiThreadIoEventLoopGroup`). No dependency declares this version, and editing the property was rejected without `--allow-build-edits`. Options:
  1. Allow build edits and remove the `netty.version` override so the BOM manages Netty.
  2. Allow build edits and set `netty.version` to a 4.2.x release.
- [ ] **TEST WebClientJavaArchiveRepository.java:78**: model says a person must decide: The `netty.version=4.1.137.Final` property pins Netty 4.1, but Reactor Netty in Boot 4 needs Netty 4.2 (`MultiThreadIoEventLoopGroup`). Fixing it means editing that property, which needs `--allow-build-edits`. Options:
  1. Allow the build edit and remove `netty.version` so the BOM manages Netty.
  2. Allow the build edit and set it to the Boot-managed 4.2.x version.
  3. Replace Reactor Netty with `JdkClientHttpConnector`.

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
   - Why: Spring Boot 4 BOM no longer manages Janino, so both janino artifacts need explicit versions. 3.1.12 is the version Boot 3.5 managed.
2. **MODULE_RELOCATION** for COMPILE LocalPropertyEnvironmentPostProcessor.java (model call 4, attempt 1, US$0.05)
   - Files: `src/main/java/no/difi/move/kosmos/config/LocalPropertyEnvironmentPostProcessor.java`
   - Why: Boot 4 moved EnvironmentPostProcessor to `org.springframework.boot` in core `spring-boot`, already on the classpath. Check any spring.factories key uses the new name.

## Errors left

18 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 4 | US$0.05 |
| fix | 6 | US$0.40 |
| report | 1 | US$0.03 |
| **Total** | **11** | **US$0.48** |

92893 input and 5616 output tokens.

---

Run `20261203-090345-233d`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
