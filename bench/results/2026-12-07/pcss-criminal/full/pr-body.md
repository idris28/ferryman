## Spring Boot 3.5.12 to 4.2.0

Outcome: **PARTIAL** (every remaining error is blocked or reported). The build is not green yet: see "Needs a decision" below.

This run ended PARTIAL on the upgrade from Spring Boot 3.5.12 to 4.2.0, stopping because every remaining error (13 left) was blocked or reported. Most of the change came from the recipe, which touched 58 files. On top of that, two model patches were kept: `SecurityConfig.java` now uses `PathPatternRequestMatcher` in place of the removed `AntPathRequestMatcher`, and `SoapConfig.java` now implements `WsConfigurer` and uses `JacksonJsonHttpMessageConverter`. The most important thing to check is test coverage: only 6 tests ran after the upgrade, against 77 before. The JAXB schema generation in `pcss-criminal-model` and `pcss-criminal-secure-model` still fails, so none of these changes, including the security matcher swap, have been verified by the full suite.

Worth a second look:
- `SecurityConfig.java` was changed by both the recipe and the call 17 patch, which states that patterns, rules and order are kept, but no executed test confirms that access is not widened.
- `MainPortHealthControllerTest.java` still does not compile because `HealthEndpoint.health()` now returns `HealthDescriptor`, and an earlier attempt to fix its stubs broke other tests.

### What changed

- OpenRewrite recipe: 58 files, +264 -301
- SPRING_SECURITY_7: 1 patch in `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`
  - Spring Security 7 removed AntPathRequestMatcher. PathPatternRequestMatcher keeps the same patterns, rules and order, so access is not widened.
- SPRING_FRAMEWORK_7: 1 patch in `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SoapConfig.java`
  - WsConfigurerAdapter was removed, so implement WsConfigurer instead. The Jackson 2 converter becomes JacksonJsonHttpMessageConverter, which accepts the existing Jackson 3 JsonMapper.

### Review closely

- [ ] Security-related: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPoint.java`: recipe
- [ ] Security-related: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`: recipe, patch (call 17, SPRING_SECURITY_7)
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

- [ ] **OTHER **: model says a person must decide: The JAXB plugin and `demsCase.xsd` live in `pcss-criminal-model`, and I may edit neither; the root pom has no JAXB plugin. Line 8 col 95 is probably the old `java.sun.com/xml/ns/jaxb` binding namespace or version, which newer JAXB plugins reject. Options: allow editing `pcss-criminal-model/pom.xml` to raise or adjust the JAXB plugin version, or allow changing the XSD binding to `https://jakarta.ee/xml/ns/jaxb` version 3.0.
- [ ] **OTHER **: model says a person must decide: The parse error comes from the JAXB plugin in `pcss-criminal-model/pom.xml`, which I can't edit or see. The root `pom.xml` has no JAXB plugin, and `pcss-2.xsd` line 45 isn't visible. Options:
  1. (a) Provide `pcss-criminal-model/pom.xml` so its JAXB plugin `<version>` can be raised.
  2. (b) Allow `--allow-build-edits` to change that plugin's configuration, for example schema access settings.
- [ ] **OTHER **: model says a person must decide: The JAXB schema parse fails in `pcss-criminal-model`, whose `pom.xml` declares the JAXB plugin and is not editable here. The root `pom.xml` has no related setting. Options:
  1. Allow editing `pcss-criminal-model/pom.xml` to raise the JAXB plugin `<version>` (likely a Jakarta-compatible jaxb-maven-plugin).
  2. Re-run with `--allow-build-edits` if the cause is external schema access settings or `pcss-1.xsd` line 24.
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: model says a person must decide: The schema parsing fails in the `pcss-criminal-secure-model` JAXB plugin (`pcss-secure-2.xsd`, line 13, column 83). That plugin is configured in `pcss-criminal-secure-model/pom.xml`, which I can't edit and can't see. Options:
  1. Make that module pom editable so the JAXB plugin `<version>` can be raised.
  2. Inspect the XSD at that line.
  3. Allow `--allow-build-edits` to add pluginManagement to the parent.
- [ ] **OTHER **: model says a person must decide: The JAXB/XJC failure comes from the `pcss-criminal-secure-model` module, but only the parent pom.xml is editable. Its JAXB plugin and the XSD are not visible, so the cause of the error at line 15, column 46 can't be confirmed. Options:
  1. Allow editing `pcss-criminal-secure-model/pom.xml` to raise the JAXB plugin `<version>`.
  2. Have a person inspect `pcss-secure-3.xsd` at line 15.
- [ ] **OTHER **: model says a person must decide: The JAXB schema error comes from `pcss-criminal-secure-model`, but its `pom.xml` (the JAXB plugin configuration) is not provided or editable. The root pom has no JAXB plugin. Options:
  1. Supply that module's pom so its JAXB plugin `<version>` can be raised.
  2. Inspect line 64 of `pcss-secure-3.xsd` for an import/binding problem, which needs `--allow-build-edits`.
- [ ] **OTHER **: model says a person must decide: The JAXB schema-parse failure comes from `pcss-criminal-secure-model/pom.xml` (or `pcss-secure-3.xsd` line 70), and I can't edit or see either file; the root pom has no JAXB plugin. Options:
  1. Make that module pom editable so I can raise its JAXB plugin version (e.g. `org.jvnet.jaxb:jaxb-maven-plugin` 4.x).
  2. Have someone inspect the XSD at 70:46.
- [ ] **COMPILE MainPortHealthControllerTest.java:25**: model says a person must decide: In Boot 4, `HealthEndpoint.health()` returns `HealthDescriptor`, not `Health`. Fixing the stubs needs new setup code, such as mocked descriptors, which goes beyond import, type and annotation changes. The earlier attempt did this and caused failures in other tests. Options: allow mocking `HealthDescriptor`/`IndicatedHealthDescriptor`; refactor the controller to accept a status supplier; or rewrite as a `@SpringBootTest` with a health indicator.

### Tests

Executed (run minus skipped): 77 before, 6 after; 0 failure(s), 0 error(s) after.

---

Generated by Ferryman (run `20261207-114727-10cd`, 24 model call(s), US$0.67). The full report is `report.md` in the run folder.
