# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.7 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/admin/AdminSecurityConfig.java`: recipe
- `src/main/java/knemognition/heartauth/orchestrator/api/interceptors/tenant/TenantSecurityConfig.java`: recipe
- `src/main/java/knemognition/heartauth/orchestrator/pairings/app/mappers/PairingsMapper.java`: recipe
- `src/test/java/knemognition/heartauth/orchestrator/api/interceptors/admin/AdminApiKeyAuthenticationProviderTest.java`: recipe
- `src/test/java/knemognition/heartauth/orchestrator/pairings/app/mappers/PairingsMapperTest.java`: recipe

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

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 173 | none |
| Run / failures / errors / skipped | 173 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 23 | +82 -71 |
| Project formatter (Stage 1b) | 0 | - |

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

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-143025-927d`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
