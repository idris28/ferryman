# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.7 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

The run ended PARTIAL on the upgrade from Spring Boot 3.5.7 to 4.2.0, stopping because every remaining error is blocked or reported. Six of 173 tests now error where none did before. The OpenRewrite recipe made most of the change across 23 files. Three small patches were kept on top of it: a Hibernate 7 import move in `DeviceEntity.java`, and a `(Collection) null` cast in `AdminApiKeyAuthenticationToken.java` and `TenantApiKeyAuthenticationToken.java` to resolve the new Spring Security 7 constructor ambiguity. The most important thing to check is the blocked Spring Cloud incompatibility, because Spring Cloud 2025.1.5 supports only Boot 4.0.x and 4.1.x. That incompatibility is what breaks `SecurityJwtIntegrationTest`, `TenantsModuleIntegrationTest` and `OrchestratorApplicationTests`, so the branch can't merge as-is until someone chooses between a newer release train and a Boot 4.1.x parent, either of which needs `--allow-build-edits`.

Worth a second look:
- The recipe changed `AdminSecurityConfig.java` and `TenantSecurityConfig.java`, but the integration tests that would exercise them don't start yet, so their behaviour under Spring Security 7 is unverified.
- The model was not sure a Spring Cloud release supporting Boot 4.2 exists yet, so check that before choosing the release-train option.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/admin/AdminSecurityConfig.java`: recipe
- `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/tenant/TenantSecurityConfig.java`: recipe
- `src/main/java/knemognition/heartauth/orchestrator/pairings/app/mappers/PairingsMapper.java`: recipe
- `src/test/java/knemognition/heartauth/orchestrator/api/interceptors/admin/AdminApiKeyAuthenticationProviderTest.java`: recipe
- `src/test/java/knemognition/heartauth/orchestrator/pairings/app/mappers/PairingsMapperTest.java`: recipe
- `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/admin/AdminApiKeyAuthenticationToken.java`: patch (call 4, SPRING_SECURITY_7)
- `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/tenant/TenantApiKeyAuthenticationToken.java`: patch (call 6, SPRING_SECURITY_7)

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/knemognition/heartauth/orchestrator/OrchestratorApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/knemognition/heartauth/orchestrator/api/interceptors/admin/AdminApiKeyAuthenticationProviderTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/knemognition/heartauth/orchestrator/api/rest/v1/AdminControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/knemognition/heartauth/orchestrator/api/rest/v1/MobileControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/knemognition/heartauth/orchestrator/api/rest/v1/TenantControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/knemognition/heartauth/orchestrator/firebase/infrastructure/sender/FirebaseSenderImplTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/knemognition/heartauth/orchestrator/pairings/app/handlers/CompletePairingHandlerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/knemognition/heartauth/orchestrator/pairings/app/handlers/InitPairingHandlerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/knemognition/heartauth/orchestrator/pairings/app/mappers/PairingsMapperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/knemognition/heartauth/orchestrator/security/app/handlers/DecryptJweHandlerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/test/config/TestPostgresConfig.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

- [ ] **TEST knemognition.heartauth.orchestrator.security.SecurityJwtIntegrationTest#shouldIssueAndVerifyEs256Token**: model says a person must decide: Spring Cloud 2025.1.5 does not support Boot 4.2.0. Fixing this needs a change to the BOM import or the parent version, and both are outside `<dependencies>`, so they require `--allow-build-edits`. Options:
  1. Upgrade the `spring-cloud-dependencies` import to a release train that supports Boot 4.2.
  2. Downgrade the parent to Boot 4.1.x.
  3. Set `spring.cloud.compatibility-verifier.enabled=false` (hides the incompatibility; not recommended).
- [ ] **TEST knemognition.heartauth.orchestrator.tenants.app.TenantsModuleIntegrationTest#shouldPersistHashedApiKeyAlongsideTenant**: model says a person must decide: Spring Cloud 2025.1.5 does not support Boot 4.2.0. Fixing this means editing the dependencyManagement BOM or the parent version, and neither is allowed here. Options, each needing --allow-build-edits:
  1. Move spring-cloud-dependencies to a release train that supports Boot 4.2.
  2. Set the parent to Boot 4.1.x.
  3. Set spring.cloud.compatibility-verifier.enabled=false (not recommended).
- [ ] **TEST knemognition.heartauth.orchestrator.OrchestratorApplicationTests#shouldExposeMobileWellKnownJwk**: model says a person must decide: Spring Cloud 2025.1.5 supports only Boot 4.0.x and 4.1.x, but the project uses Boot 4.2.0. I can't confirm which Spring Cloud release supports 4.2, and a wrong guess won't resolve. Options:
  1. Change the parent to Boot 4.1.x; this may fall outside "dependency versions only".
  2. Move `spring-cloud-dependencies` to a release that supports Boot 4.2, once it exists.
  3. Wait for that release.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 173 | 173 |
| Run / failures / errors / skipped | 173 / 0 / 0 / 0 | 173 / 0 / 6 / 0 |

**6 tests fail after the upgrade.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 23 | +82 -71 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: UNKNOWN (1 patch) | 1 | +1 -1 |
| Fix loop: SPRING_SECURITY_7 (2 patches) | 2 | +2 -2 |

### Recipe

- `pom.xml`
- `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/admin/AdminSecurityConfig.java`
- `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/tenant/TenantSecurityConfig.java`
- `src/main/java/knemognition/heartauth/orchestrator/challenges/api/FlowStatus.java`
- `src/main/java/knemognition/heartauth/orchestrator/challenges/app/handlers/CompleteChallengeHandler.java`
- `src/main/java/knemognition/heartauth/orchestrator/firebase/infrastructure/messaging/sender/FirebaseSenderImpl.java`
- `src/main/java/knemognition/heartauth/orchestrator/pairings/api/FlowStatus.java`
- `src/main/java/knemognition/heartauth/orchestrator/pairings/app/handlers/CompletePairingHandler.java`
- `src/main/java/knemognition/heartauth/orchestrator/pairings/app/mappers/PairingsMapper.java`
- `src/main/java/knemognition/heartauth/orchestrator/security/api/DecryptJweCmd.java`
- `src/main/java/knemognition/heartauth/orchestrator/security/app/handlers/DecryptJweHandler.java`
- `src/main/resources/application.yml`
- `src/test/java/knemognition/heartauth/orchestrator/OrchestratorApplicationTests.java`
- `src/test/java/knemognition/heartauth/orchestrator/api/interceptors/admin/AdminApiKeyAuthenticationProviderTest.java`
- `src/test/java/knemognition/heartauth/orchestrator/api/rest/v1/AdminControllerTest.java`
- `src/test/java/knemognition/heartauth/orchestrator/api/rest/v1/MobileControllerTest.java`
- `src/test/java/knemognition/heartauth/orchestrator/api/rest/v1/TenantControllerTest.java`
- `src/test/java/knemognition/heartauth/orchestrator/firebase/infrastructure/sender/FirebaseSenderImplTest.java`
- `src/test/java/knemognition/heartauth/orchestrator/pairings/app/handlers/CompletePairingHandlerTest.java`
- `src/test/java/knemognition/heartauth/orchestrator/pairings/app/handlers/InitPairingHandlerTest.java`
- `src/test/java/knemognition/heartauth/orchestrator/pairings/app/mappers/PairingsMapperTest.java`
- `src/test/java/knemognition/heartauth/orchestrator/security/app/handlers/DecryptJweHandlerTest.java`
- `src/test/java/test/config/TestPostgresConfig.java`

### Kept patches

1. **UNKNOWN** for COMPILE DeviceEntity.java (model call 2, attempt 1, US$0.03)
   - Files: `src/main/java/knemognition/heartauth/orchestrator/users/infastructure/persistence/entity/DeviceEntity.java`
   - Why: Hibernate 7, used by Boot 4, moved `PostgreSQLEnumJdbcType` from `org.hibernate.dialect` to `org.hibernate.dialect.type`.
2. **SPRING_SECURITY_7** for COMPILE AdminApiKeyAuthenticationToken.java (model call 4, attempt 1, US$0.02)
   - Files: `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/admin/AdminApiKeyAuthenticationToken.java`
   - Why: Spring Security 7 added a builder constructor, so `super(null)` is ambiguous. The cast picks the original authorities constructor and keeps the same behavior.
3. **SPRING_SECURITY_7** for COMPILE TenantApiKeyAuthenticationToken.java (model call 6, attempt 1, US$0.02)
   - Files: `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/tenant/TenantApiKeyAuthenticationToken.java`
   - Why: Casting null selects the existing Collection constructor, which resolves the ambiguity with the new builder constructor. The token still has no authorities.

## Errors left

6 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 6 | US$0.19 |
| fix | 8 | US$0.56 |
| report | 1 | US$0.03 |
| **Total** | **15** | **US$0.78** |

144755 input and 10104 output tokens.

---

Run `20261207-143113-2840`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
