## Spring Boot 3.5.6 to 4.2.0

Outcome: **BLOCKED** (recipe-only: the errors left need the fix loop). The build is not green yet: see "Needs a decision" below.

### What changed

- OpenRewrite recipe: 62 files, +243 -239

### Review closely

- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/account/ClientRegistrationServiceImpl.java`: recipe
- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandler.java`: recipe
- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/rest/nodes/SupplyChainRestServiceImpl.java`: recipe
- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/security/SecurityConfig.java`: recipe
- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepository.java`: recipe
- [ ] Security-related: `src/test/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandlerTest.java`: recipe
- [ ] Security-related: `src/test/java/com/argosnotary/argos/service/security/jwt/AccountUserDetailsFilterTest.java`: recipe
- [ ] Security-related: `src/test/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepositoryTest.java`: recipe
- [ ] Security-related: `src/test/java/com/argosnotary/argos/service/security/oauth/OidcAuthenticationSuccessHandlerTest.java`: recipe
- [ ] pom.xml: `pom.xml`: recipe
- [ ] Test file: `src/test/java/com/argosnotary/argos/domain/crypto/KeyPairTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/domain/crypto/signing/JsonSigningSerializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/domain/nodes/OrganizationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/domain/nodes/TreeNodeTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/ArgosServiceApplicationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/ArgosTestContainers.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/JsonMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/account/PersonalAccountServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/account/ServiceAccountServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/auditlog/AuditLogAdvisorTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/itest/ArgosServiceTestIT.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/itest/DefaultTestData.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/itest/KarateClient.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/itest/ServiceClient.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/itest/crypto/CryptoHelper.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/itest/crypto/JsonSigningSerializer.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/itest/crypto/JsonSigningSerializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/itest/crypto/SigningSerializer.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/mongodb/account/PersonalAccountRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/mongodb/account/ServiceAccountRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/mongodb/attest/AttestationRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/mongodb/layout/LayoutRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/mongodb/link/LinkRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/mongodb/nodes/NodeRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/mongodb/release/ReleaseDossierRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/mongodb/release/ReleaseRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/mongodb/security/RoleAssignmentRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/ArtifactMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandlerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/account/PersonalAccountMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/account/ServiceAccountRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/attest/AttestationMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/layout/ApprovalConfigurationMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/layout/LayoutMetaBlockMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/layout/RandomStringHelper.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/layout/ReleaseConfigurationMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/link/LinkMetaBlockMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/release/ReleaseRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/rest/release/ReleaseResultMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/security/SecurityConfigTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/security/jwt/AccountUserDetailsFilterTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepositoryTest.java`: recipe; TestGuard: removes or changes a check: assertEquals("Unrecognized token 'aCookie': was expecting (JSON String, Number, Array, Object or token 'null', 'true' or 'false')\n" + " at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 1, column: 8]", exception.getMessage());
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/security/oauth/OidcAuthenticationSuccessHandlerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/com/argosnotary/argos/service/verification/VerificationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/resources/application-itest.yml`: recipe
- [ ] Test file: `src/test/resources/application.yml`: recipe

### Tests

Executed (run minus skipped): 581 before, none after.

---

Generated by Ferryman (run `20261207-143037-5770`, 0 model call(s), US$0.00). The full report is `report.md` in the run folder.
