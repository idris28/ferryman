## Spring Boot 3.5.16 to 4.2.0

Outcome: **GREEN** (build is green).

The run finished GREEN, upgrading Spring Boot from 3.5.16 to 4.2.0 on branch `ferryman/boot4`, and stopped because the build is green: all 88 tests pass both before and after, with none skipped. The main change is the move from the OpenSaml4 to the OpenSaml5 classes that Spring Security 7 requires. Seven model patches touched the SAML path in `SamlAuthenticationConfiguration.java`, `DefaultSecurityConfigurer.java`, the two assertion validators and the two response converters. The patch to `JsonResponseAuthenticationSuccessHandler.java` now injects Boot 4's Jackson 3 `JsonMapper`. The most important check is that `OpenSaml5AuthenticationProvider.AssertionValidator.withDefaults()` in `DatabaseUserSamlAssertionValidator.java` and `GroupMembershipSamlAssertionValidator.java` really applies the same default assertion validation as the OpenSaml4 version. These validators decide who gets authenticated, and the run data does not show that any test exercises SAML login end to end.

Worth a second look:
- `JsonResponseAuthenticationSuccessHandler.java` was changed by both the recipe and a patch, so confirm the JSON it writes on successful login keeps the same shape now that it is serialised by Jackson 3.
- The patch to `pom.xml` added `spring-boot-starter-mustache` to bring in the relocated `MustacheProperties`, so confirm that a new starter dependency is acceptable for this library.

### What changed

- OpenRewrite recipe: 15 files, +53 -27
- SPRING_SECURITY_7: 7 patches in `authentication_lib/src/main/java/org/octri/authentication/DefaultSecurityConfigurer.java`, `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`, `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider in the same package replaces it. The SAML bean definition elsewhere must switch to OpenSaml5 as well.
  - Spring Security 7 removed the OpenSaml4 classes; switch to the OpenSaml5 provider and logout resolver. The read-only converter and validator still reference OpenSaml4 tokens.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. The import was only used by Javadoc links, so I dropped it and changed the links to plain {@code} text.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider; OpenSaml5AuthenticationProvider.ResponseToken offers the same getResponse()/getToken() API, so conversion logic is unchanged.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.AssertionValidator.withDefaults() applies the same default assertion validation. The database user check is unchanged.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.AssertionValidator.withDefaults() supplies the same default assertion validation, and the group check is unchanged.
  - Spring Security 7 removed OpenSaml4AuthenticationProvider. OpenSaml5AuthenticationProvider.ResponseToken has the same getResponse()/getToken() API, so the conversion logic stays unchanged.
- MODULE_RELOCATION: 2 patches in `authentication_lib/src/main/java/org/octri/authentication/config/TemplateConfiguration.java`, `pom.xml`, `authentication_lib/src/main/java/org/octri/authentication/server/controller/ErrorController.java`
  - Boot 4 moved MustacheProperties to `org.springframework.boot.mustache.autoconfigure` in the spring-boot-mustache module. The spring-boot-starter-mustache dependency makes sure that module is on the classpath.
  - Boot 4 moved servlet ErrorAttributes to org.springframework.boot.webmvc.error. That is the spring-boot-webmvc module, already on the classpath since BasicErrorController resolves, so no starter needed.
- JACKSON_3: 1 patch in `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`
  - The Jackson 2 converter returns a Jackson 2 ObjectMapper. The fix injects Boot 4's auto-configured Jackson 3 JsonMapper, which the HTTP converter also uses.

### Review closely

- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/rest/UserApiController.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/AuthenticationUserDetails.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/JsonResponseAuthenticationSuccessHandler.java`: recipe, patch (call 20, JACKSON_3)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/ApplicationSaml2AuthenticatedPrincipal.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlAuthenticationFailureHandler.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/service/SessionEventService.java`: recipe
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/DefaultSecurityConfigurer.java`: patch (call 2, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/config/SamlAuthenticationConfiguration.java`: patch (call 4, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/AssertionUtils.java`: patch (call 10, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserAuthenticationConverter.java`: patch (call 12, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/DatabaseUserSamlAssertionValidator.java`: patch (call 14, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/GroupMembershipSamlAssertionValidator.java`: patch (call 16, SPRING_SECURITY_7)
- [ ] Security-related: `authentication_lib/src/main/java/org/octri/authentication/server/security/saml/SamlResponseUserDetailsAuthenticationConverter.java`: patch (call 18, SPRING_SECURITY_7)
- [ ] pom.xml: `authentication_lib/pom.xml`: recipe
- [ ] pom.xml: `pom.xml`: recipe, patch (call 6, MODULE_RELOCATION)
- [ ] Test file: `authentication_lib/src/test/java/org/octri/authentication/server/security/service/EmailNotificationServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)

### Tests

Executed (run minus skipped): 88 before, 88 after; 0 failure(s), 0 error(s) after.

---

Generated by Ferryman (run `20261203-091140-4cdb`, 21 model call(s), US$1.02). The full report is `report.md` in the run folder.
