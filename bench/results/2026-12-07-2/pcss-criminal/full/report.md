# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.12 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The run ended GREEN on the upgrade from Spring Boot 3.5.12 to 4.2.0, stopping because the build is green, with all 77 tests passing both before and after. However, it also records 11 errors left and eight blocked JAXB schema-generation items in `pcss-criminal-model` and `pcss-criminal-secure-model`, so confirm those modules build before merging. The main change is the recipe's rewrite of 58 files (+264/−301), plus four model patches in `SecurityConfig.java`, `SoapConfig.java` and `MainPortHealthControllerTest.java` that cost US$0.68 across 24 calls. The most important check is the JACKSON_3 patch in `SoapConfig.java`, which changed main code to fix a test failure. Declaring the bean as `JsonMapper` makes Boot's own `jacksonJsonMapper` back off, which changes which mapper every `ObjectMapper` injection point receives.

Worth a second look:
- `SecurityConfig.java` swaps `AntPathRequestMatcher` for `PathPatternRequestMatcher`, and the patch says patterns, order and permissions are unchanged, so compare the matchers line by line.
- `MainPortHealthControllerTest.java` now stubs mocked `IndicatedHealthDescriptor`s instead of real `Health` objects, so it no longer exercises the actual Boot 4 health shape.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPoint.java`: recipe
- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`: recipe, patch (call 17, SPRING_SECURITY_7)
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
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/observability/MainPortHealthControllerTest.java`: recipe; assertions unchanged (checked by TestGuard), patch (call 22, UNKNOWN)
- `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/utils/LogBuilderTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantDeserializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantSerializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/utils/InstantUtilsTest.java`: recipe; assertions unchanged (checked by TestGuard)

### Main code changed to fix a test failure

A test failed and main code was changed to make it pass. Check the test was wrong to fail.

- `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SoapConfig.java`: patch (call 24, JACKSON_3)

## Decisions for you

- [ ] **OTHER **: model says a person must decide: The JAXB failure is in `pcss-criminal-model`, but only the root `pom.xml` is editable, and it has no JAXB plugin. A person must choose:
  1. Allow editing `pcss-criminal-model/pom.xml` to raise the JAXB plugin `<version>`.
  2. Rerun with `--allow-build-edits`.
  3. Check `demsCase.xsd` line 8, column 95 (for example, an external import).
- [ ] **OTHER **: model says a person must decide: The failing JAXB/XJC plugin is configured in `pcss-criminal-model/pom.xml`, which I can't see or edit. Root `pom.xml` has no JAXB settings. A person should check `pcss-2.xsd` at line 45, column 67, then either:
  1. raise the JAXB plugin `<version>` in `pcss-criminal-model/pom.xml` (add that file to the editable set), or
  2. fix the schema if it is invalid.
- [ ] **OTHER **: model says a person must decide: The schema parse failure comes from the JAXB code-generation plugin in `pcss-criminal-model/pom.xml`. That file is not editable here and its plugin details are unknown; the root pom has no JAXB configuration. Options:
  1. Allow editing that module pom to raise the JAXB plugin version, e.g. to `org.jvnet.jaxb:jaxb-maven-plugin` 4.x.
  2. Inspect `pcss-1.xsd` line 24 manually.
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: model says a person must decide: The schema-parsing error comes from the JAXB/XJC plugin in `pcss-criminal-secure-model/pom.xml`, which I can't edit; the root pom has no JAXB plugin. A person can:
  1. allow editing that module pom so its JAXB plugin `<version>` can be raised, or
  2. inspect `pcss-secure-2.xsd` line 13, column 83, in case the schema itself is the problem.
- [ ] **OTHER **: model says a person must decide: The schema error comes from the JAXB code-generation plugin in `pcss-criminal-secure-model/pom.xml`, which I am not allowed to edit. The root `pom.xml` has no JAXB plugin. I also can't see `pcss-secure-3.xsd` line 15. Options:
  1. Grant edit access to the module pom and raise the JAXB plugin `<version>`.
  2. Show the XSD so someone can check whether the schema itself is at fault.
- [ ] **OTHER **: model says a person must decide: The XJC schema-parse failure (`pcss-secure-3.xsd`, line 64) comes from the JAXB plugin in `pcss-criminal-secure-model/pom.xml`. That file isn't editable here, and the root pom has no JAXB plugin. Options:
  1. Allow editing that module pom to raise its JAXB plugin version.
  2. Inspect line 64 of the XSD for a schema problem.
  3. Rerun with `--allow-build-edits`.
- [ ] **OTHER **: model says a person must decide: The schema error comes from the JAXB plugin in `pcss-criminal-secure-model/pom.xml`. I can't see or edit that file, and the root pom has no JAXB plugin. Options:
  1. Allow editing the module pom to raise the JAXB plugin `<version>` to one compatible with Boot 4.2 and Jakarta EE 11.
  2. Have a person inspect `pcss-secure-3.xsd` at line 70, column 46, or its bindings.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 77 | 77 |
| Run / failures / errors / skipped | 77 / 0 / 0 / 0 | 77 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 58 | +264 -301 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: SPRING_SECURITY_7 (1 patch) | 1 | +5 -3 |
| Fix loop: SPRING_FRAMEWORK_7 (1 patch) | 1 | +6 -7 |
| Fix loop: UNKNOWN (1 patch) | 1 | +8 -3 |
| Fix loop: JACKSON_3 (1 patch) | 1 | +1 -2 |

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

1. **SPRING_SECURITY_7** for COMPILE SecurityConfig.java (model call 17, attempt 1, US$0.04)
   - Files: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`
   - Why: AntPathRequestMatcher was removed in Spring Security 7. PathPatternRequestMatcher replaces it with the same patterns, in the same order, and same permissions.
2. **SPRING_FRAMEWORK_7** for COMPILE SoapConfig.java (model call 20, attempt 2, US$0.07)
   - Files: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SoapConfig.java`
   - Why: The Spring WS adapter class is gone, so implement `WsConfigurer`. The Jackson 3 `JsonMapper` needs `JacksonJsonHttpMessageConverter` instead of the Jackson 2 `MappingJackson2HttpMessageConverter`.
3. **UNKNOWN** for COMPILE MainPortHealthControllerTest.java (model call 22, attempt 1, US$0.07)
   - Files: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/observability/MainPortHealthControllerTest.java`
   - Why: Boot 4 HealthEndpoint.health() returns HealthDescriptor, not Health. The stubs now return mocked IndicatedHealthDescriptors with the same UP/DOWN status. Assertions are unchanged.
4. **JACKSON_3** for TEST (model call 24, attempt 1, US$0.08)
   - Files: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SoapConfig.java`
   - Why: Declaring the bean as `JsonMapper` makes Boot's `@ConditionalOnMissingBean` `jacksonJsonMapper` back off. That leaves one primary mapper for `ObjectMapper` injection.
   - Note: made to fix a test failure

## Errors left

11 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 12 | US$0.22 |
| fix | 12 | US$0.47 |
| report | 1 | US$0.06 |
| **Total** | **25** | **US$0.74** |

119812 input and 13258 output tokens.

---

Run `20261207-134000-ea82`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
