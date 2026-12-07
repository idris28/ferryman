# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

This upgrade from Spring Boot 3.5.16 to 4.2.0 finished GREEN: the run stopped because the build is green, with all 88 tests passing before and after and no blocked items. The main change is the move from Spring Security's removed OpenSAML 4 classes to their OpenSaml5 equivalents. That touches `OpenSaml5AuthenticationProvider`, its `ResponseToken`, the default assertion validator and `OpenSaml5LogoutRequestResolver`, across `SamlAuthenticationConfiguration.java`, `DefaultSecurityConfigurer.java` and the SAML converter and validator classes. A smaller part of the change is relocated Boot 4 modules and a switch to Jackson 3. The most important check is that `DatabaseUserSamlAssertionValidator.java` and `GroupMembershipSamlAssertionValidator.java` still apply the same database-user and group-membership rules on top of OpenSaml5's `AssertionValidator.withDefaults()`. These classes decide who can log in via SAML, and the run data doesn't show that the tests exercise a SAML login.

Worth a second look:
- `JsonResponseAuthenticationSuccessHandler.java` was changed by both the recipe and a patch, and it now injects Boot 4's Jackson 3 `JsonMapper` instead of a Jackson 2 converter, so confirm the JSON written on successful login is unchanged.
- The root `pom.xml` gained `spring-boot-starter-mustache` after three attempts to resolve the relocated `MustacheProperties` in `TemplateConfiguration.java`, so confirm that dependency belongs in the root POM.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `authentication_lib/src/main/java/org/octri/authentication/server/rest/UserApiController.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/AuthenticationUserDetails.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`: recipe, patch (call 24, JACKSON_3)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/ApplicationSaml2AuthenticatedPrincipal.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlAuthenticationFailureHandler.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/service/SessionEventService.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/DefaultSecurityConfigurer.java`: patch (call 2, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`: patch (call 4, SPRING_SECURITY_7), patch (call 6, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`: patch (call 14, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`: patch (call 16, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`: patch (call 18, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`: patch (call 20, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`: patch (call 22, SPRING_SECURITY_7)

### pom.xml

Dependency and build changes.

- `authentication_lib/pom.xml`: recipe
- `pom.xml`: recipe, patch (call 10, MODULE_RELOCATION)

### Test file

Check that every test still checks what it did before.

- `authentication_lib/src/test/java/org/octri/authentication/server/security/service/EmailNotificationServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 88 | 88 |
| Run / failures / errors / skipped | 88 / 0 / 0 / 0 | 88 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 15 | +53 -27 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: SPRING_SECURITY_7 (8 patches) | 7 | +19 -20 |
| Fix loop: MODULE_RELOCATION (2 patches) | 3 | +9 -2 |
| Fix loop: JACKSON_3 (1 patch) | 1 | +6 -8 |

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

### Kept patches

1. **SPRING_SECURITY_7** for COMPILE DefaultSecurityConfigurer.java (model call 2, attempt 1, US$0.09)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/DefaultSecurityConfigurer.java`
   - Why: Spring Security 7 removed the OpenSAML 4 classes. OpenSaml5AuthenticationProvider in the same package replaces it, and the SAML auth rules stay the same.
2. **SPRING_SECURITY_7** for COMPILE SamlAuthenticationConfiguration.java (model call 4, attempt 1, US$0.11)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider; OpenSaml5AuthenticationProvider is the replacement. The converter and validator files need the matching OpenSaml5 token types.
3. **SPRING_SECURITY_7** for COMPILE SamlAuthenticationConfiguration.java (model call 6, attempt 1, US$0.09)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`
   - Why: Spring Security 7 removed the OpenSaml4 classes. OpenSaml5LogoutRequestResolver is the drop-in replacement with the same constructor and parameters-consumer API.
4. **MODULE_RELOCATION** for COMPILE TemplateConfiguration.java (model call 10, attempt 3, US$0.09)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/config/TemplateConfiguration.java`, `pom.xml`
   - Why: Boot 4 moved MustacheProperties to the spring-boot-mustache module (`org.springframework.boot.mustache.autoconfigure`). spring-boot-starter-mustache puts that module on the classpath.
5. **MODULE_RELOCATION** for COMPILE ErrorController.java (model call 12, attempt 1, US$0.04)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/controller/ErrorController.java`
   - Why: Boot 4 moved servlet `ErrorAttributes` to `org.springframework.boot.webmvc.error`. That package ships with spring-boot-webmvc, which `BasicErrorController` already uses, so no new starter.
6. **SPRING_SECURITY_7** for COMPILE AssertionUtils.java (model call 14, attempt 1, US$0.04)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`
   - Why: The removed OpenSaml4AuthenticationProvider class was imported only for Javadoc links. Dropped the import and made the links plain text. No runtime or security behavior changes.
7. **SPRING_SECURITY_7** for COMPILE DatabaseUserAuthenticationConverter.java (model call 16, attempt 1, US$0.10)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.ResponseToken provides the same getResponse() and getToken() methods, and the conversion logic is unchanged.
8. **SPRING_SECURITY_7** for COMPILE DatabaseUserSamlAssertionValidator.java (model call 18, attempt 1, US$0.14)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`
   - Why: Security 7 removed OpenSaml4AuthenticationProvider; OpenSaml5's AssertionValidator.withDefaults() provides the default assertion checks, and the database user check is unchanged.
9. **SPRING_SECURITY_7** for COMPILE GroupMembershipSamlAssertionValidator.java (model call 20, attempt 1, US$0.08)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. This switches to OpenSaml5AuthenticationProvider with the default assertion validator and keeps the group check unchanged.
10. **SPRING_SECURITY_7** for COMPILE SamlResponseUserDetailsAuthenticationConverter.java (model call 22, attempt 1, US$0.10)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`
   - Why: Security 7 drops OpenSaml4AuthenticationProvider; OpenSaml5AuthenticationProvider.ResponseToken has the same getResponse()/getToken() API, so the conversion logic is unchanged.
11. **JACKSON_3** for COMPILE JsonResponseAuthenticationSuccessHandler.java (model call 24, attempt 1, US$0.07)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`
   - Why: The success handler was taking a Jackson 2 converter. It now injects Boot 4's auto-configured Jackson 3 `JsonMapper` directly, the same mapper the converter used.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 11 | US$0.21 |
| fix | 13 | US$1.05 |
| report | 1 | US$0.03 |
| **Total** | **25** | **US$1.29** |

219096 input and 20901 output tokens.

---

Run `20261207-121426-ec1e`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
