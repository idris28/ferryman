# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This run is PARTIAL: the upgrade from Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` stopped because every remaining error is blocked or reported, with 2 errors left and no test results after the upgrade (581 tests passed before). The main change is the automated recipe edit across 62 files, plus five model patches for Jackson 3, Spring Security 7 and build configuration. Those patches remove the `JavaTimeModule` bean from `JsonMapperConfig.java`, switch `SecurityConfig.java` and `CustomStatelessAuthorizationRequestRepository.java` to the new APIs, and add `useJakartaEe` and a test-scoped webflux test starter to `pom.xml`. The most important thing to check is that the build still does not compile, because `JsonMapperTest.java` depends on the removed `dateTimeModule()` bean. None of the changes, including the security-related ones, has been verified by a test run. Model cost was US$0.56 over 12 calls.

Worth a second look:
- TestGuard flagged that the recipe changed the expected Jackson error-message assertion in `CustomStatelessAuthorizationRequestRepositoryTest.java`.
- `SecurityConfig.java` now builds its trusted issuers with `fromTrustedIssuers(Collection<String>)` instead of the removed constructor, and no test has run against this change.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/com/argosnotary/argos/service/account/ClientRegistrationServiceImpl.java`: recipe
- `src/main/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandler.java`: recipe
- `src/main/java/com/argosnotary/argos/service/rest/nodes/SupplyChainRestServiceImpl.java`: recipe
- `src/main/java/com/argosnotary/argos/service/security/SecurityConfig.java`: recipe, patch (call 6, SPRING_SECURITY_7)
- `src/main/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepository.java`: recipe, patch (call 8, JACKSON_3)
- `src/test/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandlerTest.java`: recipe
- `src/test/java/com/argosnotary/argos/service/security/jwt/AccountUserDetailsFilterTest.java`: recipe
- `src/test/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepositoryTest.java`: recipe
- `src/test/java/com/argosnotary/argos/service/security/oauth/OidcAuthenticationSuccessHandlerTest.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe, patch (call 4, BUILD_CONFIG), patch (call 12, MODULE_RELOCATION)

### Test file

Check that every test still checks what it did before.

- `src/test/java/com/argosnotary/argos/domain/crypto/KeyPairTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/domain/crypto/signing/JsonSigningSerializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/domain/nodes/OrganizationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/domain/nodes/TreeNodeTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/ArgosServiceApplicationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/ArgosTestContainers.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/JsonMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/account/PersonalAccountServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/account/ServiceAccountServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/auditlog/AuditLogAdvisorTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/itest/ArgosServiceTestIT.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/itest/DefaultTestData.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/itest/KarateClient.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/itest/ServiceClient.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/itest/crypto/CryptoHelper.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/itest/crypto/JsonSigningSerializer.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/itest/crypto/JsonSigningSerializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/itest/crypto/SigningSerializer.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/mongodb/account/PersonalAccountRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/mongodb/account/ServiceAccountRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/mongodb/attest/AttestationRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/mongodb/layout/LayoutRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/mongodb/link/LinkRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/mongodb/nodes/NodeRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/mongodb/release/ReleaseDossierRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/mongodb/release/ReleaseRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/mongodb/security/RoleAssignmentRepositoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/ArtifactMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandlerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/account/PersonalAccountMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/account/ServiceAccountRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/attest/AttestationMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/layout/ApprovalConfigurationMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/layout/LayoutMetaBlockMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/layout/RandomStringHelper.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/layout/ReleaseConfigurationMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/link/LinkMetaBlockMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/release/ReleaseRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/rest/release/ReleaseResultMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/security/SecurityConfigTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/security/jwt/AccountUserDetailsFilterTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepositoryTest.java`: recipe; TestGuard: removes or changes a check: assertEquals("Unrecognized token 'aCookie': was expecting (JSON String, Number, Array, Object or token 'null', 'true' or 'false')\n" + " at [Source: REDACTED (`StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION` disabled); line: 1, column: 8]", exception.getMessage());
- `src/test/java/com/argosnotary/argos/service/security/oauth/OidcAuthenticationSuccessHandlerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/argosnotary/argos/service/verification/VerificationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/resources/application-itest.yml`: recipe
- `src/test/resources/application.yml`: recipe

## Decisions for you

- [ ] **COMPILE JsonMapperTest.java:34**: model says a person must decide: Jackson 3 has no `JavaTimeModule`, because java.time support is built into databind. `JsonMapperConfig.dateTimeModule()` is gone too. Fixing `testNotNull` and the injected module field would change what the test checks. Options:
  1. A person rewrites or removes `testNotNull` and the `module` field.
  2. Add a placeholder `JacksonModule` bean named `dateTimeModule()`.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 581 | none |
| Run / failures / errors / skipped | 581 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 62 | +243 -239 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: JACKSON_3 (2 patches) | 2 | +2 -8 |
| Fix loop: BUILD_CONFIG (1 patch) | 1 | +1 -0 |
| Fix loop: SPRING_SECURITY_7 (1 patch) | 1 | +1 -1 |
| Fix loop: MODULE_RELOCATION (1 patch) | 1 | +5 -0 |

### Recipe

- `pom.xml`
- `src/main/java/com/argosnotary/argos/domain/crypto/signing/JsonSigningSerializer.java`
- `src/main/java/com/argosnotary/argos/service/JsonMapperConfig.java`
- `src/main/java/com/argosnotary/argos/service/account/ClientRegistrationServiceImpl.java`
- `src/main/java/com/argosnotary/argos/service/auditlog/AuditLogAdvisor.java`
- `src/main/java/com/argosnotary/argos/service/mongodb/MongoConfig.java`
- `src/main/java/com/argosnotary/argos/service/mongodb/release/ReleaseDossierRepository.java`
- `src/main/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandler.java`
- `src/main/java/com/argosnotary/argos/service/rest/nodes/SupplyChainRestServiceImpl.java`
- `src/main/java/com/argosnotary/argos/service/rest/release/ReleaseResultMapper.java`
- `src/main/java/com/argosnotary/argos/service/security/SecurityConfig.java`
- `src/main/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepository.java`
- `src/main/java/com/argosnotary/argos/service/verification/ArtifactMatcher.java`
- `src/main/java/com/argosnotary/argos/service/verification/ArtifactsVerificationContext.java`
- `src/main/java/com/argosnotary/argos/service/verification/ExpectedEndProductsVerification.java`
- `src/main/resources/application.yml`
- `src/test/java/com/argosnotary/argos/domain/crypto/KeyPairTest.java`
- `src/test/java/com/argosnotary/argos/domain/crypto/signing/JsonSigningSerializerTest.java`
- `src/test/java/com/argosnotary/argos/domain/nodes/OrganizationTest.java`
- `src/test/java/com/argosnotary/argos/domain/nodes/TreeNodeTest.java`
- `src/test/java/com/argosnotary/argos/service/ArgosServiceApplicationTest.java`
- `src/test/java/com/argosnotary/argos/service/ArgosTestContainers.java`
- `src/test/java/com/argosnotary/argos/service/JsonMapperTest.java`
- `src/test/java/com/argosnotary/argos/service/account/PersonalAccountServiceTest.java`
- `src/test/java/com/argosnotary/argos/service/account/ServiceAccountServiceTest.java`
- `src/test/java/com/argosnotary/argos/service/auditlog/AuditLogAdvisorTest.java`
- `src/test/java/com/argosnotary/argos/service/itest/ArgosServiceTestIT.java`
- `src/test/java/com/argosnotary/argos/service/itest/DefaultTestData.java`
- `src/test/java/com/argosnotary/argos/service/itest/KarateClient.java`
- `src/test/java/com/argosnotary/argos/service/itest/ServiceClient.java`
- `src/test/java/com/argosnotary/argos/service/itest/crypto/CryptoHelper.java`
- `src/test/java/com/argosnotary/argos/service/itest/crypto/JsonSigningSerializer.java`
- `src/test/java/com/argosnotary/argos/service/itest/crypto/JsonSigningSerializerTest.java`
- `src/test/java/com/argosnotary/argos/service/itest/crypto/SigningSerializer.java`
- `src/test/java/com/argosnotary/argos/service/mongodb/account/PersonalAccountRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/mongodb/account/ServiceAccountRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/mongodb/attest/AttestationRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/mongodb/layout/LayoutRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/mongodb/link/LinkRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/mongodb/nodes/NodeRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/mongodb/release/ReleaseDossierRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/mongodb/release/ReleaseRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/mongodb/security/RoleAssignmentRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/ArtifactMapperTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandlerTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/account/PersonalAccountMapperTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/account/ServiceAccountRestServiceTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/attest/AttestationMapperTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/layout/ApprovalConfigurationMapperTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/layout/LayoutMetaBlockMapperTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/layout/RandomStringHelper.java`
- `src/test/java/com/argosnotary/argos/service/rest/layout/ReleaseConfigurationMapperTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/link/LinkMetaBlockMapperTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/release/ReleaseRestServiceTest.java`
- `src/test/java/com/argosnotary/argos/service/rest/release/ReleaseResultMapperTest.java`
- `src/test/java/com/argosnotary/argos/service/security/SecurityConfigTest.java`
- `src/test/java/com/argosnotary/argos/service/security/jwt/AccountUserDetailsFilterTest.java`
- `src/test/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepositoryTest.java`
- `src/test/java/com/argosnotary/argos/service/security/oauth/OidcAuthenticationSuccessHandlerTest.java`
- `src/test/java/com/argosnotary/argos/service/verification/VerificationTest.java`
- `src/test/resources/application-itest.yml`
- `src/test/resources/application.yml`

### Kept patches

1. **JACKSON_3** for COMPILE JsonMapperConfig.java (model call 2, attempt 1, US$0.07)
   - Files: `src/main/java/com/argosnotary/argos/service/JsonMapperConfig.java`
   - Why: Jackson 3 includes java.time support in jackson-databind, and `JavaTimeModule` no longer exists, so the module bean and its import are removed.
2. **BUILD_CONFIG** for COMPILE RestArtifact.java (model call 4, attempt 1, US$0.06)
   - Files: `pom.xml`
   - Why: openapi-generator 7.16.0 ignores useSpringBoot4 and falls back to javax; useJakartaEe makes the generated api execution emit jakarta.validation and jakarta.annotation imports.
3. **SPRING_SECURITY_7** for COMPILE SecurityConfig.java (model call 6, attempt 1, US$0.06)
   - Files: `src/main/java/com/argosnotary/argos/service/security/SecurityConfig.java`
   - Why: Security 7 removed the trusted-issuers Collection constructor. The `fromTrustedIssuers(Collection<String>)` factory keeps the same trusted issuer set.
4. **JACKSON_3** for COMPILE CustomStatelessAuthorizationRequestRepository.java (model call 8, attempt 1, US$0.09)
   - Files: `src/main/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepository.java`
   - Why: Spring Security 7's Jackson 3 `SecurityJacksonModules.getModules` returns `JacksonModule`s that `JsonMapper.builder().addModules` accepts; the Jackson 2 `SecurityJackson2Modules` returns old `Module`s.
5. **MODULE_RELOCATION** for COMPILE SecurityConfigTest.java (model call 12, attempt 1, US$0.09)
   - Files: `pom.xml`
   - Why: The import is already correct; `AutoConfigureWebTestClient` lives in the spring-boot-webtestclient module, which comes in via the test-scoped `spring-boot-starter-webflux-test`.

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 6 | US$0.10 |
| fix | 6 | US$0.46 |
| report | 1 | US$0.06 |
| **Total** | **13** | **US$0.62** |

121043 input and 6593 output tokens.

---

Run `20261207-143138-072f`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
