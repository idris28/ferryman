## Spring Boot 3.5.12 to 4.2.0

Outcome: **BLOCKED** (recipe-only: the errors left need the fix loop). The build is not green yet: see "Needs a decision" below.

### What changed

- OpenRewrite recipe: 58 files, +264 -301

### Review closely

- [ ] Security-related: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/MyBasicAuthenticationEntryPoint.java`: recipe
- [ ] Security-related: `pcss-criminal-application/src/main/java/ca/bc/gov/open/pcsscriminalapplication/configuration/SecurityConfig.java`: recipe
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

### Tests

Executed (run minus skipped): 77 before, 6 after; 0 failure(s), 0 error(s) after.

---

Generated by Ferryman (run `20261202-215239-7b83`, 0 model call(s), US$0.00). The full report is `report.md` in the run folder.
