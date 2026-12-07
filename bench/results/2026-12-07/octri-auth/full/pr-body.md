## Spring Boot 3.5.16 to 4.2.0

Outcome: **GREEN** (build is green).

This upgrade from Spring Boot 3.5.16 to 4.2.0 finished GREEN: the run stopped because the build is green, with all 88 tests passing before and after and no blocked items. The main change is the move from Spring Security's removed OpenSAML 4 classes to their OpenSaml5 equivalents. That touches `OpenSaml5AuthenticationProvider`, its `ResponseToken`, the default assertion validator and `OpenSaml5LogoutRequestResolver`, across `SamlAuthenticationConfiguration.java`, `DefaultSecurityConfigurer.java` and the SAML converter and validator classes. A smaller part of the change is relocated Boot 4 modules and a switch to Jackson 3. The most important check is that `DatabaseUserSamlAssertionValidator.java` and `GroupMembershipSamlAssertionValidator.java` still apply the same database-user and group-membership rules on top of OpenSaml5's `AssertionValidator.withDefaults()`. These classes decide who can log in via SAML, and the run data doesn't show that the tests exercise a SAML login.

Worth a second look:
- `JsonResponseAuthenticationSuccessHandler.java` was changed by both the recipe and a patch, and it now injects Boot 4's Jackson 3 `JsonMapper` instead of a Jackson 2 converter, so confirm the JSON written on successful login is unchanged.
- The root `pom.xml` gained `spring-boot-starter-mustache` after three attempts to resolve the relocated `MustacheProperties` in `TemplateConfiguration.java`, so confirm that dependency belongs in the root POM.

### What changed

- OpenRewrite recipe: 15 files, +53 -27
- SPRING_SECURITY_7: 8 patches in `authentication_lib/src/main/java/org/octri/authentication/DefaultSecurityConfigurer.java`, `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`
  - Spring Security 7 removed the OpenSAML 4 classes. OpenSaml5AuthenticationProvider in the same package replaces it, and the SAML auth rules stay the same.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider; OpenSaml5AuthenticationProvider is the replacement. The converter and validator files need the matching OpenSaml5 token types.
  - Spring Security 7 removed the OpenSaml4 classes. OpenSaml5LogoutRequestResolver is the drop-in replacement with the same constructor and parameters-consumer API.
  - The removed OpenSaml4AuthenticationProvider class was imported only for Javadoc links. Dropped the import and made the links plain text. No runtime or security behavior changes.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.ResponseToken provides the same getResponse() and getToken() methods, and the conversion logic is unchanged.
  - Security 7 removed OpenSaml4AuthenticationProvider; OpenSaml5's AssertionValidator.withDefaults() provides the default assertion checks, and the database user check is unchanged.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. This switches to OpenSaml5AuthenticationProvider with the default assertion validator and keeps the group check unchanged.
  - Security 7 drops OpenSaml4AuthenticationProvider; OpenSaml5AuthenticationProvider.ResponseToken has the same getResponse()/getToken() API, so the conversion logic is unchanged.
- MODULE_RELOCATION: 2 patches in `authentication_lib/src/main/java/org/octri/authentication/config/TemplateConfiguration.java`, `pom.xml`, `authentication_lib/src/main/java/org/octri/authentication/server/controller/ErrorController.java`
  - Boot 4 moved MustacheProperties to the spring-boot-mustache module (`org.springframework.boot.mustache.autoconfigure`). spring-boot-starter-mustache puts that module on the classpath.
  - Boot 4 moved servlet `ErrorAttributes` to `org.springframework.boot.webmvc.error`. That package ships with spring-boot-webmvc, which `BasicErrorController` already uses, so no new starter.
- JACKSON_3: 1 patch in `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`
  - The success handler was taking a Jackson 2 converter. It now injects Boot 4's auto-configured Jackson 3 `JsonMapper` directly, the same mapper the converter used.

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

Generated by Ferryman (run `20261207-121426-ec1e`, 25 model call(s), US$1.29). The full report is `report.md` in the run folder.
