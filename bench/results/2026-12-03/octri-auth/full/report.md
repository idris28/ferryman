# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The run finished GREEN, upgrading Spring Boot from 3.5.16 to 4.2.0 on branch `ferryman/boot4`, and stopped because the build is green: all 88 tests pass both before and after, with none skipped. The main change is the move from the OpenSaml4 to the OpenSaml5 classes that Spring Security 7 requires. Seven model patches touched the SAML path in `SamlAuthenticationConfiguration.java`, `DefaultSecurityConfigurer.java`, the two assertion validators and the two response converters. The patch to `JsonResponseAuthenticationSuccessHandler.java` now injects Boot 4's Jackson 3 `JsonMapper`. The most important check is that `OpenSaml5AuthenticationProvider.AssertionValidator.withDefaults()` in `DatabaseUserSamlAssertionValidator.java` and `GroupMembershipSamlAssertionValidator.java` really applies the same default assertion validation as the OpenSaml4 version. These validators decide who gets authenticated, and the run data does not show that any test exercises SAML login end to end.

Worth a second look:
- `JsonResponseAuthenticationSuccessHandler.java` was changed by both the recipe and a patch, so confirm the JSON it writes on successful login keeps the same shape now that it is serialised by Jackson 3.
- The patch to `pom.xml` added `spring-boot-starter-mustache` to bring in the relocated `MustacheProperties`, so confirm that a new starter dependency is acceptable for this library.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `authentication_lib/src/main/java/org/octri/authentication/server/rest/UserApiController.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/AuthenticationUserDetails.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`: recipe, patch (call 20, JACKSON_3)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/ApplicationSaml2AuthenticatedPrincipal.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlAuthenticationFailureHandler.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/server/security/service/SessionEventService.java`: recipe
- `authentication_lib/src/main/java/org/octri/authentication/DefaultSecurityConfigurer.java`: patch (call 2, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`: patch (call 4, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`: patch (call 10, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`: patch (call 12, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`: patch (call 14, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`: patch (call 16, SPRING_SECURITY_7)
- `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`: patch (call 18, SPRING_SECURITY_7)

### pom.xml

Dependency and build changes.

- `authentication_lib/pom.xml`: recipe
- `pom.xml`: recipe, patch (call 6, MODULE_RELOCATION)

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
| Fix loop: SPRING_SECURITY_7 (7 patches) | 7 | +19 -20 |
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
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider in the same package replaces it. The SAML bean definition elsewhere must switch to OpenSaml5 as well.
2. **SPRING_SECURITY_7** for COMPILE SamlAuthenticationConfiguration.java (model call 4, attempt 1, US$0.12)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`
   - Why: Spring Security 7 removed the OpenSaml4 classes; switch to the OpenSaml5 provider and logout resolver. The read-only converter and validator still reference OpenSaml4 tokens.
3. **MODULE_RELOCATION** for COMPILE TemplateConfiguration.java (model call 6, attempt 1, US$0.06)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/config/TemplateConfiguration.java`, `pom.xml`
   - Why: Boot 4 moved MustacheProperties to `org.springframework.boot.mustache.autoconfigure` in the spring-boot-mustache module. The spring-boot-starter-mustache dependency makes sure that module is on the classpath.
4. **MODULE_RELOCATION** for COMPILE ErrorController.java (model call 8, attempt 1, US$0.05)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/controller/ErrorController.java`
   - Why: Boot 4 moved servlet ErrorAttributes to org.springframework.boot.webmvc.error. That is the spring-boot-webmvc module, already on the classpath since BasicErrorController resolves, so no starter needed.
5. **SPRING_SECURITY_7** for COMPILE AssertionUtils.java (model call 10, attempt 1, US$0.04)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. The import was only used by Javadoc links, so I dropped it and changed the links to plain {@code} text.
6. **SPRING_SECURITY_7** for COMPILE DatabaseUserAuthenticationConverter.java (model call 12, attempt 1, US$0.10)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider; OpenSaml5AuthenticationProvider.ResponseToken offers the same getResponse()/getToken() API, so conversion logic is unchanged.
7. **SPRING_SECURITY_7** for COMPILE DatabaseUserSamlAssertionValidator.java (model call 14, attempt 1, US$0.14)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.AssertionValidator.withDefaults() applies the same default assertion validation. The database user check is unchanged.
8. **SPRING_SECURITY_7** for COMPILE GroupMembershipSamlAssertionValidator.java (model call 16, attempt 1, US$0.08)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.AssertionValidator.withDefaults() supplies the same default assertion validation, and the group check is unchanged.
9. **SPRING_SECURITY_7** for COMPILE SamlResponseUserDetailsAuthenticationConverter.java (model call 18, attempt 1, US$0.10)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`
   - Why: Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.ResponseToken has the same getResponse()/getToken() API, so the conversion logic stays unchanged.
10. **JACKSON_3** for COMPILE JsonResponseAuthenticationSuccessHandler.java (model call 20, attempt 1, US$0.06)
   - Files: `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`
   - Why: The Jackson 2 converter returns a Jackson 2 ObjectMapper. The fix injects Boot 4's auto-configured Jackson 3 JsonMapper, which the HTTP converter also uses.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 10 | US$0.15 |
| fix | 10 | US$0.83 |
| report | 1 | US$0.03 |
| **Total** | **21** | **US$1.02** |

172397 input and 16386 output tokens.

---

Run `20261203-091140-4cdb`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
