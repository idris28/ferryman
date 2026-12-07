# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The upgrade from Spring Boot 3.5.16 to 4.2.0 finished GREEN and stopped because the build is green, with all 88 tests passing before and after and no blocked items. Most of the hand-applied work moves the SAML integration from the removed OpenSAML 4 classes to their OpenSaml5 replacements, as Spring Security 7 requires. The affected classes are `OpenSaml5AuthenticationProvider`, `ResponseToken`, `AssertionValidator.withDefaults()` and `OpenSaml5LogoutRequestResolver`, used across `SamlAuthenticationConfiguration.java`, `DefaultSecurityConfigurer.java` and the SAML converters and validators. The most important thing to check is that SAML login, assertion validation (the database-user and group-membership checks) and logout NameID handling still behave as before. The patches describe these as drop-in replacements, but the run data does not show any of the 88 tests exercising the SAML flow.

Worth a second look:
- `JsonResponseAuthenticationSuccessHandler.java` now takes Boot 4's auto-configured Jackson 3 `JsonMapper` instead of a Jackson 2 mapper, so any external callers that use the old constructor will break.
- `pom.xml` gained `spring-boot-starter-mustache` so that `TemplateConfiguration.java` can resolve the relocated `MustacheProperties`, and that fix took 3 attempts.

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
| Fix loop: JACKSON_3 (1 patch) | 1 | +5 -6 |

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
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider replaces it. SamlAuthenticationConfiguration's bean must also switch to OpenSaml5.
2. **SPRING_SECURITY_7** for COMPILE SamlAuthenticationConfiguration.java (model call 4, attempt 1, US$0.11)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`
   - Why: Spring Security 7 removed OpenSAML 4 support. OpenSaml5AuthenticationProvider is the direct replacement, with the same converter and validator setters.
3. **SPRING_SECURITY_7** for COMPILE SamlAuthenticationConfiguration.java (model call 6, attempt 1, US$0.09)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`
   - Why: Spring Security 7 removed OpenSaml4 classes; OpenSaml5LogoutRequestResolver offers the same constructor and setParametersConsumer API, preserving logout NameID behavior.
4. **MODULE_RELOCATION** for COMPILE TemplateConfiguration.java (model call 10, attempt 3, US$0.07)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/config/TemplateConfiguration.java`, `pom.xml`
   - Why: In Boot 4, MustacheProperties moved to org.springframework.boot.mustache.autoconfigure, which ships in spring-boot-mustache. spring-boot-starter-mustache pulls that module in.
5. **MODULE_RELOCATION** for COMPILE ErrorController.java (model call 12, attempt 1, US$0.05)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/controller/ErrorController.java`
   - Why: Boot 4 moved servlet ErrorAttributes to org.springframework.boot.webmvc.error. That module is already present because BasicErrorController resolves, so no starter is needed.
6. **SPRING_SECURITY_7** for COMPILE AssertionUtils.java (model call 14, attempt 1, US$0.04)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. Its import was only used by Javadoc links, so I dropped the import and changed the links to {@code}.
7. **SPRING_SECURITY_7** for COMPILE DatabaseUserAuthenticationConverter.java (model call 16, attempt 1, US$0.10)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.ResponseToken replaces it with the same getResponse()/getToken() API, so authentication logic is unchanged.
8. **SPRING_SECURITY_7** for COMPILE DatabaseUserSamlAssertionValidator.java (model call 18, attempt 1, US$0.15)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`
   - Why: Security 7 removed OpenSaml4AuthenticationProvider; OpenSaml5's AssertionValidator.withDefaults() supplies the same default assertion validation, and the database user check is unchanged.
9. **SPRING_SECURITY_7** for COMPILE GroupMembershipSamlAssertionValidator.java (model call 20, attempt 1, US$0.08)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5's `AssertionValidator.withDefaults()` replaces the deprecated default validator. The group check is unchanged.
10. **SPRING_SECURITY_7** for COMPILE SamlResponseUserDetailsAuthenticationConverter.java (model call 22, attempt 1, US$0.10)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.ResponseToken offers the same getResponse()/getToken() API, so the converter logic stays unchanged.
11. **JACKSON_3** for COMPILE JsonResponseAuthenticationSuccessHandler.java (model call 24, attempt 1, US$0.07)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`
   - Why: MappingJackson2HttpMessageConverter returns a Jackson 2 mapper. This injects Boot 4's auto-configured Jackson 3 JsonMapper instead. Any callers or tests using the old constructor need updating.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 11 | US$0.20 |
| fix | 13 | US$1.05 |
| report | 1 | US$0.03 |
| **Total** | **25** | **US$1.29** |

219220 input and 20506 output tokens.

---

Run `20261207-135906-c334`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
