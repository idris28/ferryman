## Spring Boot 3.5.12 to 4.2.0

Outcome: **PARTIAL** (every remaining error is blocked or reported). The build is not green yet: see "Needs a decision" below.

The run ended **PARTIAL** on the upgrade from Spring Boot 3.5.12 to 4.2.0. It stopped because every remaining error was either blocked or reported, leaving 13 errors in the build. Most of the change came from the recipe, which edited 58 files across all modules, including every POM. Two model fixes were also kept:

- **`SecurityConfig.java`**: `AntPathRequestMatcher`, removed in Spring Security 7, was replaced with `PathPatternRequestMatcher`.
- **`SoapConfig.java`**: it moved from `WsConfigurerAdapter` to `WsConfigurer` and from the Jackson 2 converter to `JacksonJsonHttpMessageConverter` built on the Jackson 3 `JsonMapper`.

The most important thing to check is the `SecurityConfig.java` diff. The model says the same patterns are kept in the same order, so access is not widened. Only 6 of the original 77 tests ran after the upgrade, so tests have not confirmed that claim.

Worth a second look:
- Eight blocked errors have no project file the tool was allowed to edit, so they likely need a rerun with `--allow-build-edits` or a manual change to the build files.
- The `SoapConfig.java` fix had an UNKNOWN failure class and took 2 attempts, and its switch to Jackson 3 serialization was not covered by the 6 tests that ran.

### What changed

- OpenRewrite recipe: 58 files, +264 -301
- SPRING_SECURITY_7: 1 patch in `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`
  - AntPathRequestMatcher was removed in Spring Security 7. PathPatternRequestMatcher replaces it with the same patterns and order, so access is not widened.
- UNKNOWN: 1 patch in `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SoapConfig.java`
  - Spring WS 5 removed WsConfigurerAdapter in favour of WsConfigurer. The Jackson 2 converter is replaced by JacksonJsonHttpMessageConverter, built with the Jackson 3 JsonMapper.

### Review closely

- [ ] Security-related: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPoint.java`: recipe
- [ ] Security-related: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`: recipe, patch (call 10, SPRING_SECURITY_7)
- [ ] Security-related: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPointTest.java`: recipe
- [ ] pom.xml: `pcss-criminal-application/pom.xml`: recipe
- [ ] pom.xml: `pcss-criminal-common/pom.xml`: recipe
- [ ] pom.xml: `pcss-criminal-model/pom.xml`: recipe
- [ ] pom.xml: `pcss-criminal-secure-model/pom.xml`: recipe
- [ ] pom.xml: `pom.xml`: recipe
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPointTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/accesscontroller/GetFileAccessTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalApprMethodSecureTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalApprMethodTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalCountSecureTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalCountTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalResourceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalSecureTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/GetAppearanceCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/SetAppearanceCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/appearancecontroller/SetAppearanceMethodCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/GetCrownAssignmentTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/SetCounselDetailCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/SetCrownAssignmentTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/crowncontroller/SetCrownFileDetailTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/GetClosedFileTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/GetFileDetailCriminalSecureTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/GetFileDetailCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/SetFileNoteTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/filecontroller/demsCasesController/GetDemsCaseMappingTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/healthcontroller/GetHealthTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/healthcontroller/GetPingTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/hearingcontroller/SetHearingRestrictionCriminalTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/personnelcontroller/GetPersonnelAvailDetailTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/personnelcontroller/GetPersonnelAvailabilityTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/personnelcontroller/GetPersonnelSearchTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/synccontroller/GetSyncCriminalAppearanceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/controller/synccontroller/GetSyncCriminalHearingRestrictionTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/observability/MainPortHealthControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-application/src/test/java/ca/bc/gov/open/pcsscriminalapplication/utils/LogBuilderTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantDeserializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/serializer/InstantSerializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `pcss-criminal-common/src/test/java/ca/bc/gov/open/pcsscriminalcommon/utils/InstantUtilsTest.java`: recipe; assertions unchanged (checked by TestGuard)

### Needs a decision

- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **COMPILE MainPortHealthControllerTest.java:25**: model says a person must decide: In Boot 4, `HealthEndpoint.health()` returns `HealthDescriptor`, and `Health` no longer converts to it. Fixing this needs new stubbing code, not just import or type changes, which test-file rules forbid. Options: (a) Mock `HealthDescriptor`, stub `getStatus()` to UP/DOWN, and return the mock. (b) Build a real `HealthEndpoint` from a registry holding an UP/DOWN indicator. (c) Have the controller depend on a `Status` supplier.

### Tests

Executed (run minus skipped): 77 before, 6 after; 0 failure(s), 0 error(s) after.

---

Generated by Ferryman (run `20261203-090225-4a8a`, 16 model call(s), US$0.37). The full report is `report.md` in the run folder.
