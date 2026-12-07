# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/com/argosnotary/argos/service/account/ClientRegistrationServiceImpl.java`: recipe
- `src/main/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandler.java`: recipe
- `src/main/java/com/argosnotary/argos/service/rest/nodes/SupplyChainRestServiceImpl.java`: recipe
- `src/main/java/com/argosnotary/argos/service/security/SecurityConfig.java`: recipe
- `src/main/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepository.java`: recipe
- `src/test/java/com/argosnotary/argos/service/rest/RestServiceExceptionHandlerTest.java`: recipe
- `src/test/java/com/argosnotary/argos/service/security/jwt/AccountUserDetailsFilterTest.java`: recipe
- `src/test/java/com/argosnotary/argos/service/security/oauth/CustomStatelessAuthorizationRequestRepositoryTest.java`: recipe
- `src/test/java/com/argosnotary/argos/service/security/oauth/OidcAuthenticationSuccessHandlerTest.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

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

None.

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

## Errors left

755 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-143037-5770`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
