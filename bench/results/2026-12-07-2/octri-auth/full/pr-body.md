## Spring Boot 3.5.16 to 4.2.0

Outcome: **GREEN** (build is green).

The upgrade from Spring Boot 3.5.16 to 4.2.0 finished GREEN and stopped because the build is green, with all 88 tests passing before and after and no blocked items. Most of the hand-applied work moves the SAML integration from the removed OpenSAML 4 classes to their OpenSaml5 replacements, as Spring Security 7 requires. The affected classes are `OpenSaml5AuthenticationProvider`, `ResponseToken`, `AssertionValidator.withDefaults()` and `OpenSaml5LogoutRequestResolver`, used across `SamlAuthenticationConfiguration.java`, `DefaultSecurityConfigurer.java` and the SAML converters and validators. The most important thing to check is that SAML login, assertion validation (the database-user and group-membership checks) and logout NameID handling still behave as before. The patches describe these as drop-in replacements, but the run data does not show any of the 88 tests exercising the SAML flow.

Worth a second look:
- `JsonResponseAuthenticationSuccessHandler.java` now takes Boot 4's auto-configured Jackson 3 `JsonMapper` instead of a Jackson 2 mapper, so any external callers that use the old constructor will break.
- `pom.xml` gained `spring-boot-starter-mustache` so that `TemplateConfiguration.java` can resolve the relocated `MustacheProperties`, and that fix took 3 attempts.

### What changed

- OpenRewrite recipe: 15 files, +53 -27
- SPRING_SECURITY_7: 8 patches in `authentication_lib/src/main/java/org/octri/authentication/DefaultSecurityConfigurer.java`, `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider replaces it. SamlAuthenticationConfiguration's bean must also switch to OpenSaml5.
  - Spring Security 7 removed OpenSAML 4 support. OpenSaml5AuthenticationProvider is the direct replacement, with the same converter and validator setters.
  - Spring Security 7 removed OpenSaml4 classes; OpenSaml5LogoutRequestResolver offers the same constructor and setParametersConsumer API, preserving logout NameID behavior.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. Its import was only used by Javadoc links, so I dropped the import and changed the links to {@code}.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.ResponseToken replaces it with the same getResponse()/getToken() API, so authentication logic is unchanged.
  - Security 7 removed OpenSaml4AuthenticationProvider; OpenSaml5's AssertionValidator.withDefaults() supplies the same default assertion validation, and the database user check is unchanged.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5's `AssertionValidator.withDefaults()` replaces the deprecated default validator. The group check is unchanged.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.ResponseToken offers the same getResponse()/getToken() API, so the converter logic stays unchanged.
- MODULE_RELOCATION: 2 patches in `authentication_lib/src/main/java/org/octri/authentication/config/TemplateConfiguration.java`, `pom.xml`, `authentication_lib/src/main/java/org/octri/authentication/server/controller/ErrorController.java`
  - In Boot 4, MustacheProperties moved to org.springframework.boot.mustache.autoconfigure, which ships in spring-boot-mustache. spring-boot-starter-mustache pulls that module in.
  - Boot 4 moved servlet ErrorAttributes to org.springframework.boot.webmvc.error. That module is already present because BasicErrorController resolves, so no starter is needed.
- JACKSON_3: 1 patch in `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`
  - MappingJackson2HttpMessageConverter returns a Jackson 2 mapper. This injects Boot 4's auto-configured Jackson 3 JsonMapper instead. Any callers or tests using the old constructor need updating.

### Review closely

- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/rest/UserApiController.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/AuthenticationUserDetails.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`: recipe, patch (call 24, JACKSON_3)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/ApplicationSaml2AuthenticatedPrincipal.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlAuthenticationFailureHandler.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/service/SessionEventService.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/DefaultSecurityConfigurer.java`: patch (call 2, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`: patch (call 4, SPRING_SECURITY_7), patch (call 6, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`: patch (call 14, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`: patch (call 16, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`: patch (call 18, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`: patch (call 20, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`: patch (call 22, SPRING_SECURITY_7)
- [ ] pom.xml: `authentication_lib/pom.xml`: recipe
- [ ] pom.xml: `pom.xml`: recipe, patch (call 10, MODULE_RELOCATION)
- [ ] Test file: `authentication_lib/src/test/java/org/octri/authentication/server/security/service/EmailNotificationServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)

### Tests

Executed (run minus skipped): 88 before, 88 after; 0 failure(s), 0 error(s) after.

---

Generated by Ferryman (run `20261207-135906-c334`, 25 model call(s), US$1.29). The full report is `report.md` in the run folder.
