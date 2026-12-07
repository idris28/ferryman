## Spring Boot 3.5.6 to 4.2.0

Outcome: **PARTIAL** (every remaining error is blocked or reported). The build is not green yet: see "Needs a decision" below.

This run is PARTIAL: the upgrade from Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` stopped because every remaining error is blocked or reported, with 2 errors left and no test results after the upgrade (581 tests passed before). The main change is the automated recipe edit across 62 files, plus five model patches for Jackson 3, Spring Security 7 and build configuration. Those patches remove the `JavaTimeModule` bean from `JsonMapperConfig.java`, switch `SecurityConfig.java` and `CustomStatelessAuthorizationRequestRepository.java` to the new APIs, and add `useJakartaEe` and a test-scoped webflux test starter to `pom.xml`. The most important thing to check is that the build still does not compile, because `JsonMapperTest.java` depends on the removed `dateTimeModule()` bean. None of the changes, including the security-related ones, has been verified by a test run. Model cost was US$0.56 over 12 calls.

Worth a second look:
- TestGuard flagged that the recipe changed the expected Jackson error-message assertion in `CustomStatelessAuthorizationRequestRepositoryTest.java`.
- `SecurityConfig.java` now builds its trusted issuers with `fromTrustedIssuers(Collection<String>)` instead of the removed constructor, and no test has run against this change.

### What changed

- OpenRewrite recipe: 62 files, +243 -239
- JACKSON_3: 2 patches in `src/main/java/com/argosnotary/argos/service/JsonMapperConfig.java`, `src/main/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepository.java`
  - Jackson 3 includes java.time support in jackson-databind, and `JavaTimeModule` no longer exists, so the module bean and its import are removed.
  - Spring Security 7's Jackson 3 `SecurityJacksonModules.getModules` returns `JacksonModule`s that `JsonMapper.builder().addModules` accepts; the Jackson 2 `SecurityJackson2Modules` returns old `Module`s.
- BUILD_CONFIG: 1 patch in `pom.xml`
  - openapi-generator 7.16.0 ignores useSpringBoot4 and falls back to javax; useJakartaEe makes the generated api execution emit jakarta.validation and jakarta.annotation imports.
- SPRING_SECURITY_7: 1 patch in `src/main/java/com/argosnotary/argos/service/security/SecurityConfig.java`
  - Security 7 removed the trusted-issuers Collection constructor. The `fromTrustedIssuers(Collection<String>)` factory keeps the same trusted issuer set.
- MODULE_RELOCATION: 1 patch in `pom.xml`
  - The import is already correct; `AutoConfigureWebTestClient` lives in the spring-boot-webtestclient module, which comes in via the test-scoped `spring-boot-starter-webflux-test`.

### Review closely

- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/account/ClientRegistrationServiceImpl.java`: recipe
- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandler.java`: recipe
- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/rest/nodes/SupplyChainRestServiceImpl.java`: recipe
- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/security/SecurityConfig.java`: recipe, patch (call 6, SPRING_SECURITY_7)
- [ ] Security-related: `src/main/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepository.java`: recipe, patch (call 8, JACKSON_3)
- [ ] Security-related: `src/test/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandlerTest.java`: recipe
- [ ] Security-related: `src/test/java/com/argosnotary/argos/service/security/jwt/AccountUserDetailsFilterTest.java`: recipe
- [ ] Security-related: `src/test/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepositoryTest.java`: recipe
- [ ] Security-related: `src/test/java/com/argosnotary/argos/service/security/oauth/OidcAuthenticationSuccessHandlerTest.java`: recipe
- [ ] pom.xml: `pom.xml`: recipe, patch (call 4, BUILD_CONFIG), patch (call 12, MODULE_RELOCATION)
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

### Needs a decision

- [ ] **COMPILE JsonMapperTest.java:34**: model says a person must decide: Jackson 3 has no `JavaTimeModule`, because java.time support is built into databind. `JsonMapperConfig.dateTimeModule()` is gone too. Fixing `testNotNull` and the injected module field would change what the test checks. Options:
  1. A person rewrites or removes `testNotNull` and the `module` field.
  2. Add a placeholder `JacksonModule` bean named `dateTimeModule()`.

### Tests

Executed (run minus skipped): 581 before, none after.

---

Generated by Ferryman (run `20261207-143138-072f`, 13 model call(s), US$0.62). The full report is `report.md` in the run folder.
