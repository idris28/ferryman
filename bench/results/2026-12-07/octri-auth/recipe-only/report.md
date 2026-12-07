# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `authentication_lib/src/main/java/org/octri/authentication/server/rest/UserApiController.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/AuthenticationUserDetails.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/ApplicationSaml2AuthenticatedPrincipal.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlAuthenticationFailureHandler.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/service/SessionEventService.java`: recipe

### pom.xml

Dependency and build changes.

- `authentication_lib/pom.xml`: recipe
- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `authentication_lib/src/test/java/org/octri/authentication/server/security/service/EmailNotificationServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 88 | none |
| Run / failures / errors / skipped | 88 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 15 | +53 -27 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `authentication_lib/pom.xml`
- `authentication_lib/src/main/java/org/octri/authentication/server/controller/ErrorController.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/rest/UserApiController.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/AuthenticationUserDetails.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/exception/DuplicateEmailException.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/exception/InvalidLdapUserDetailsException.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/exception/InvalidPasswordException.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/ApplicationSaml2AuthenticatedPrincipal.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlAuthenticationFailureHandler.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/service/PasswordGeneratorService.java`
- `authentication_lib/src/main/java/org/octri/authentication/server/security/service/SessionEventService.java`
- `authentication_lib/src/test/java/org/octri/authentication/server/security/service/EmailNotificationServiceTest.java`
- `pom.xml`

## Errors left

25 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-120756-223c`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
