# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.12 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

The run ended **PARTIAL** on the upgrade from Spring Boot 3.5.12 to 4.2.0. It stopped because every remaining error was either blocked or reported, leaving 13 errors in the build. Most of the change came from the recipe, which edited 58 files across all modules, including every POM. Two model fixes were also kept:

- **`SecurityConfig.java`**: `AntPathRequestMatcher`, removed in Spring Security 7, was replaced with `PathPatternRequestMatcher`.
- **`SoapConfig.java`**: it moved from `WsConfigurerAdapter` to `WsConfigurer` and from the Jackson 2 converter to `JacksonJsonHttpMessageConverter` built on the Jackson 3 `JsonMapper`.

The most important thing to check is the `SecurityConfig.java` diff. The model says the same patterns are kept in the same order, so access is not widened. Only 6 of the original 77 tests ran after the upgrade, so tests have not confirmed that claim.

Worth a second look:
- Eight blocked errors have no project file the tool was allowed to edit, so they likely need a rerun with `--allow-build-edits` or a manual change to the build files.
- The `SoapConfig.java` fix had an UNKNOWN failure class and took 2 attempts, and its switch to Jackson 3 serialization was not covered by the 6 tests that ran.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPoint.java`: recipe
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`: recipe, patch (call 10, SPRING_SECURITY_7)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPointTest.java`: recipe

### pom.xml

Dependency and build changes.

- `pcss-criminal-application/pom.xml`: recipe
- `pcss-criminal-common/pom.xml`: recipe
- `pcss-criminal-model/pom.xml`: recipe
- `pcss-criminal-secure-model/pom.xml`: recipe
- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPointTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/accesscontroller/GetFileAccessTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalApprMethodSecureTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalApprMethodTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalCountSecureTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalCountTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalResourceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalSecureTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/SetAppearanceCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/SetAppearanceMethodCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/GetCrownAssignmentTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/SetCounselDetailCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/SetCrownAssignmentTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/SetCrownFileDetailTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/GetClosedFileTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/GetFileDetailCriminalSecureTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/GetFileDetailCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/SetFileNoteTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/demsCasesController/GetDemsCaseMappingTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/healthcontroller/GetHealthTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/healthcontroller/GetPingTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/hearingcontroller/SetHearingRestrictionCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/personnelcontroller/GetPersonnelAvailDetailTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/personnelcontroller/GetPersonnelAvailabilityTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/personnelcontroller/GetPersonnelSearchTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/synccontroller/GetSyncCriminalAppearanceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/synccontroller/GetSyncCriminalHearingRestrictionTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/observability/MainPortHealthControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/utils/LogBuilderTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantDeserializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantSerializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/utils/InstantUtilsTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **COMPILE MainPortHealthControllerTest.java:25**: model says a person must decide: In Boot 4, `HealthEndpoint.health()` returns `HealthDescriptor`, and `Health` no longer converts to it. Fixing this needs new stubbing code, not just import or type changes, which test-file rules forbid. Options: (a) Mock `HealthDescriptor`, stub `getStatus()` to UP/DOWN, and return the mock. (b) Build a real `HealthEndpoint` from a registry holding an UP/DOWN indicator. (c) Have the controller depend on a `Status` supplier.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 77 | 6 |
| Run / failures / errors / skipped | 77 / 0 / 0 / 0 | 6 / 0 / 0 / 0 |

**Fewer tests ran after the upgrade than before.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 58 | +264 -301 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: SPRING_SECURITY_7 (1 patch) | 1 | +3 -3 |
| Fix loop: UNKNOWN (1 patch) | 1 | +6 -9 |

### Recipe

- `pcss-criminal-application/pom.xml`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPoint.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SoapConfig.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/controller/AccessController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/controller/AppearanceController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/controller/CrownController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/controller/DemsCasesController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/controller/FileController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/controller/HealthController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/controller/HearingController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/controller/PersonnelController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/controller/SyncController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/model/JustinRCCs.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/model/JustinRcc.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/observability/MainPortHealthController.java`
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/utils/LogBuilder.java`
- `pcss-criminal-application/src/main/resources/logback-spring.xml`
- `pcss-criminal-application/src/main/resources/logback.xml`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPointTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/accesscontroller/GetFileAccessTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalApprMethodSecureTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalApprMethodTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalCountSecureTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalCountTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalResourceTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalSecureTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/SetAppearanceCriminalTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/SetAppearanceMethodCriminalTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/GetCrownAssignmentTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/SetCounselDetailCriminalTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/SetCrownAssignmentTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/SetCrownFileDetailTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/GetClosedFileTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/GetFileDetailCriminalSecureTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/GetFileDetailCriminalTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/SetFileNoteTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/demsCasesController/GetDemsCaseMappingTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/healthcontroller/GetHealthTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/healthcontroller/GetPingTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/hearingcontroller/SetHearingRestrictionCriminalTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/personnelcontroller/GetPersonnelAvailDetailTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/personnelcontroller/GetPersonnelAvailabilityTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/personnelcontroller/GetPersonnelSearchTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/synccontroller/GetSyncCriminalAppearanceTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/synccontroller/GetSyncCriminalHearingRestrictionTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/observability/MainPortHealthControllerTest.java`
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/utils/LogBuilderTest.java`
- `pcss-criminal-common/pom.xml`
- `pcss-criminal-common/src/main/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantDeserializer.java`
- `pcss-criminal-common/src/main/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantSerializer.java`
- `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantDeserializerTest.java`
- `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantSerializerTest.java`
- `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/utils/InstantUtilsTest.java`
- `pcss-criminal-model/pom.xml`
- `pcss-criminal-secure-model/pom.xml`
- `pom.xml`

### Kept patches

1. **SPRING_SECURITY_7** for COMPILE SecurityConfig.java (model call 10, attempt 1, US$0.04)
   - Files: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`
   - Why: AntPathRequestMatcher was removed in Spring Security 7. PathPatternRequestMatcher replaces it with the same patterns and order, so access is not widened.
2. **UNKNOWN** for COMPILE SoapConfig.java (model call 13, attempt 2, US$0.07)
   - Files: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SoapConfig.java`
   - Why: Spring WS 5 removed WsConfigurerAdapter in favour of WsConfigurer. The Jackson 2 converter is replaced by JacksonJsonHttpMessageConverter, built with the Jackson 3 JsonMapper.

## Errors left

13 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 11 | US$0.11 |
| fix | 4 | US$0.20 |
| report | 1 | US$0.06 |
| **Total** | **16** | **US$0.37** |

56878 input and 7086 output tokens.

---

Run `20261203-090225-4a8a`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
