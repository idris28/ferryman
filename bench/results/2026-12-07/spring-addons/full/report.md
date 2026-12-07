# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.3 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

The upgrade from Spring Boot 3.5.3 to 4.2.0 on branch `ferryman/boot4` ended **PARTIAL**: the run stopped because every remaining error was either blocked or reported, and 2 errors are left. Most of the work came from the recipe, which changed 180 files (+953/−741). On top of that, three model patches were kept: `C4MethodSecurityExpressionHandler.java` and `SpringAddonsMethodSecurityExpressionHandler.java` now use Spring Security 7's `Supplier<? extends Authentication>` parameter, and `SerializationHelper.java` was switched to Framework 7's `HttpMessageConverters`. The most important thing to check is test coverage: only 2 tests ran after the upgrade, against 416 before, and both failed. That means the recipe's changes to the security-related starters, test support and samples have almost no test evidence behind them. The model work cost US$0.37 across 10 calls.

Worth a second look:
- `SerializationHelper.java` has both a kept patch, described as unverified against the 4.2 docs, and a blocked error at line 17, so confirm the patch matches whichever option is chosen for the blocked item.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `samples/oauth2-bff-reactive/src/main/java/com/c4soft/springaddons/samples/BffController.java`: recipe
- `samples/oauth2-bff-servlet/src/main/java/com/c4soft/springaddons/samples/BffController.java`: recipe
- `samples/tutorials/reactive-client/src/test/java/com/c4soft/springaddons/tutorials/ReactiveClientApplicationTest.java`: recipe
- `samples/tutorials/reactive-resource-server/src/main/java/com/c4soft/springaddons/tutorials/WebSecurityConfig.java`: recipe
- `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ReactiveResourceServerApplicationTests.java`: recipe
- `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerMultitenantDynamicApplicationTests.java`: recipe
- `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerWithAdditionalHeaderTests.java`: recipe
- `samples/tutorials/resource-server_with_introspection/src/main/java/com/c4soft/springaddons/tutorials/WebSecurityConfig.java`: recipe
- `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`: recipe
- `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`: recipe
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/main/java/com/c4soft/springaddons/tutorials/ProxiesAuthentication.java`: recipe
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/main/java/com/c4soft/springaddons/tutorials/ProxiesToken.java`: recipe
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOidcAuthenticationApplicationTests.java`: recipe
- `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithUiApplicationTests.java`: recipe
- `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/api/ApiControllerTest.java`: recipe
- `samples/tutorials/servlet-client/src/test/java/com/c4soft/springaddons/tutorials/ServletClientApplicationTests.java`: recipe
- `samples/tutorials/servlet-resource-server/src/main/java/com/c4soft/springaddons/tutorials/WebSecurityConfig.java`: recipe
- `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerApplicationTests.java`: recipe
- `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/SampleApiIntegrationTests.java`: recipe
- `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`: recipe
- `samples/webmvc-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/GreetingControllerAnnotatedTest.java`: recipe
- `samples/webmvc-jwt-default-jpa-authorities/src/main/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/PersistedGrantedAuthoritiesRetriever.java`: recipe
- `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerAnnotatedTest.java`: recipe
- `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerFluentApiTest.java`: recipe
- `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`: recipe
- `samples/webmvc-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/SampleApiIntegrationTest.java`: recipe
- `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/OpenidClaimSetBuilder.java`: recipe
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/OAuthentication.java`: recipe
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/OpenidClaimSet.java`: recipe
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/OpenidToken.java`: recipe
- `spring-addons-starter-oidc-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/webflux/AuthenticationConfigurer.java`: recipe
- `spring-addons-starter-oidc-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/webmvc/AuthenticationRequestPostProcessor.java`: recipe
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/ConfigurableClaimSetAuthoritiesConverter.java`: recipe
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/properties/condition/bean/AuthenticationConverterMissingCondition.java`: recipe
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/reactive/client/ReactiveSpringAddonsOidcClientWithLoginBeans.java`: recipe
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/reactive/client/SpringAddonsServerOAuth2AuthorizationRequestResolver.java`: recipe
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/reactive/resourceserver/ReactiveSpringAddonsOidcResourceServerBeans.java`: recipe
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOAuth2AuthorizationRequestResolver.java`: recipe
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOidcClientWithLoginBeans.java`: recipe
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/resourceserver/SpringAddonsOidcResourceServerBeans.java`: recipe
- `spring-addons-starter-oidc/src/test/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOAuth2AuthorizationRequestResolverTest.java`: recipe
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/reactive/ServerWebClientFactoryBean.java`: recipe
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/RestClientBuilderFactoryBean.java`: recipe
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/RestClientFactoryBean.java`: recipe
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/ServletWebClientFactoryBean.java`: recipe
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/spring/C4MethodSecurityExpressionHandler.java`: patch (call 2, SPRING_SECURITY_7)
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/spring/SpringAddonsMethodSecurityExpressionHandler.java`: patch (call 4, SPRING_SECURITY_7)

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe
- `samples/oauth2-bff-reactive/pom.xml`: recipe
- `samples/oauth2-bff-servlet/pom.xml`: recipe
- `samples/pom.xml`: recipe
- `samples/tutorials/reactive-client/pom.xml`: recipe
- `samples/tutorials/reactive-resource-server/pom.xml`: recipe
- `samples/tutorials/resource-server_multitenant_dynamic/pom.xml`: recipe
- `samples/tutorials/resource-server_with_additional-header/pom.xml`: recipe
- `samples/tutorials/resource-server_with_introspection/pom.xml`: recipe
- `samples/tutorials/resource-server_with_oauthentication/pom.xml`: recipe
- `samples/tutorials/resource-server_with_specialized_oauthentication/pom.xml`: recipe
- `samples/tutorials/resource-server_with_ui/pom.xml`: recipe
- `samples/tutorials/servlet-client/pom.xml`: recipe
- `samples/tutorials/servlet-resource-server/pom.xml`: recipe
- `samples/webflux-introspecting-default/pom.xml`: recipe
- `samples/webflux-introspecting-oauthentication/pom.xml`: recipe
- `samples/webflux-jwt-default/pom.xml`: recipe
- `samples/webflux-jwt-oauthentication/pom.xml`: recipe
- `samples/webmvc-introspecting-default/pom.xml`: recipe
- `samples/webmvc-introspecting-oauthentication/pom.xml`: recipe
- `samples/webmvc-jwt-default-jpa-authorities/pom.xml`: recipe
- `samples/webmvc-jwt-default/pom.xml`: recipe
- `samples/webmvc-jwt-oauthentication/pom.xml`: recipe
- `spring-addons-oauth2-test/pom.xml`: recipe
- `spring-addons-oauth2/pom.xml`: recipe
- `spring-addons-starter-oidc-test/pom.xml`: recipe
- `spring-addons-starter-oidc/pom.xml`: recipe
- `spring-addons-starter-openapi/pom.xml`: recipe
- `spring-addons-starter-recaptcha/pom.xml`: recipe
- `spring-addons-starter-rest/pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `samples/tutorials/reactive-client/src/test/java/com/c4soft/springaddons/tutorials/ReactiveClientApplicationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ReactiveResourceServerApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerMultitenantDynamicApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerWithAdditionalHeaderTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOidcAuthenticationApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithUiApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/api/ApiControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/servlet-client/src/test/java/com/c4soft/springaddons/tutorials/ServletClientApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/WebfluxIntrospectingDefaultTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/SampleApiIntegrationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/SampleApiIntegrationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_oidcauthentication/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webflux-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_oidcauthentication/SampleApiIntegrationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/SampleApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-jwt-default-jpa-authorities/src/test/resources/application.yml`: recipe
- `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `samples/webmvc-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/SampleApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `spring-addons-starter-oidc/src/test/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOAuth2AuthorizationRequestResolverTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `spring-addons-starter-recaptcha/src/test/resources/application-proxy.properties`: recipe
- `spring-addons-starter-recaptcha/src/test/resources/application.properties`: recipe

## Decisions for you

- [ ] **COMPILE SerializationHelper.java:17**: model says a person must decide: Boot's `HttpMessageConverters` moved to `org.springframework.boot.http.converter.autoconfigure`, was deprecated in 4.0, and appears gone in 4.2. Replacing it changes the public constructor and its callers. Options:
  1. Use Framework 7 `org.springframework.http.converter.HttpMessageConverters`, built explicitly.
  2. Take `ObjectProvider<HttpMessageConverter<?>>` and stream the beans.
  3. Have callers pass a `List<HttpMessageConverter<?>>`.
- [ ] **TEST ClasspathClaimsTest.java:52**: model says a person must decide: Spring Security 7 adds a third authority to the mocked `JwtAuthenticationToken`, most likely a MFA factor authority such as `FACTOR_BEARER`. Fixing this means changing the asserted count, which changes what the test checks, or changing library code I cannot edit. Options for a person:
  1. Update the assertion to 3, or filter out `FACTOR_*` authorities before counting.
  2. Change the `WithMockJwtAuth` factory so it does not add factor authorities.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 416 | 2 |
| Run / failures / errors / skipped | 416 / 0 / 0 / 0 | 2 / 2 / 0 / 0 |

**2 tests fail after the upgrade.**

**Fewer tests ran after the upgrade than before.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 180 | +953 -741 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: SPRING_SECURITY_7 (2 patches) | 2 | +4 -4 |
| Fix loop: MODULE_RELOCATION (1 patch) | 1 | +3 -2 |

### Recipe

- `pom.xml`
- `samples/oauth2-bff-reactive/pom.xml`
- `samples/oauth2-bff-reactive/src/main/java/com/c4soft/springaddons/samples/BffController.java`
- `samples/oauth2-bff-reactive/src/main/resources/application.yml`
- `samples/oauth2-bff-servlet/pom.xml`
- `samples/oauth2-bff-servlet/src/main/java/com/c4soft/springaddons/samples/BffController.java`
- `samples/oauth2-bff-servlet/src/main/resources/application.yml`
- `samples/pom.xml`
- `samples/tutorials/reactive-client/pom.xml`
- `samples/tutorials/reactive-client/src/main/resources/application-ssl.yml`
- `samples/tutorials/reactive-client/src/main/resources/application.yml`
- `samples/tutorials/reactive-client/src/test/java/com/c4soft/springaddons/tutorials/ReactiveClientApplicationTest.java`
- `samples/tutorials/reactive-resource-server/pom.xml`
- `samples/tutorials/reactive-resource-server/src/main/java/com/c4soft/springaddons/tutorials/WebSecurityConfig.java`
- `samples/tutorials/reactive-resource-server/src/main/resources/application-ssl.yml`
- `samples/tutorials/reactive-resource-server/src/main/resources/application.yml`
- `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`
- `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ReactiveResourceServerApplicationTests.java`
- `samples/tutorials/resource-server_multitenant_dynamic/pom.xml`
- `samples/tutorials/resource-server_multitenant_dynamic/src/main/resources/application-ssl.yml`
- `samples/tutorials/resource-server_multitenant_dynamic/src/main/resources/application.yml`
- `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`
- `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerMultitenantDynamicApplicationTests.java`
- `samples/tutorials/resource-server_with_additional-header/pom.xml`
- `samples/tutorials/resource-server_with_additional-header/src/main/resources/application-ssl.yml`
- `samples/tutorials/resource-server_with_additional-header/src/main/resources/application.yml`
- `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`
- `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerWithAdditionalHeaderTests.java`
- `samples/tutorials/resource-server_with_introspection/pom.xml`
- `samples/tutorials/resource-server_with_introspection/src/main/java/com/c4soft/springaddons/tutorials/WebSecurityConfig.java`
- `samples/tutorials/resource-server_with_introspection/src/main/resources/application-auth0.yml`
- `samples/tutorials/resource-server_with_introspection/src/main/resources/application-cognito.yml`
- `samples/tutorials/resource-server_with_introspection/src/main/resources/application-ssl.yml`
- `samples/tutorials/resource-server_with_introspection/src/main/resources/application.yml`
- `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`
- `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`
- `samples/tutorials/resource-server_with_oauthentication/pom.xml`
- `samples/tutorials/resource-server_with_oauthentication/src/main/resources/application-ssl.yml`
- `samples/tutorials/resource-server_with_oauthentication/src/main/resources/application.yml`
- `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`
- `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`
- `samples/tutorials/resource-server_with_specialized_oauthentication/pom.xml`
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/main/java/com/c4soft/springaddons/tutorials/ProxiesAuthentication.java`
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/main/java/com/c4soft/springaddons/tutorials/ProxiesToken.java`
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/main/java/com/c4soft/springaddons/tutorials/Proxy.java`
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/main/resources/application-ssl.yml`
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/main/resources/application.yml`
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`
- `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOidcAuthenticationApplicationTests.java`
- `samples/tutorials/resource-server_with_ui/pom.xml`
- `samples/tutorials/resource-server_with_ui/src/main/resources/application-auth0.yml`
- `samples/tutorials/resource-server_with_ui/src/main/resources/application-javascript.yml`
- `samples/tutorials/resource-server_with_ui/src/main/resources/application-ssl.yml`
- `samples/tutorials/resource-server_with_ui/src/main/resources/application.yml`
- `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithUiApplicationTests.java`
- `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/api/ApiControllerTest.java`
- `samples/tutorials/servlet-client/pom.xml`
- `samples/tutorials/servlet-client/src/main/resources/application-ssl.yml`
- `samples/tutorials/servlet-client/src/main/resources/application.yml`
- `samples/tutorials/servlet-client/src/test/java/com/c4soft/springaddons/tutorials/ServletClientApplicationTests.java`
- `samples/tutorials/servlet-resource-server/pom.xml`
- `samples/tutorials/servlet-resource-server/src/main/java/com/c4soft/springaddons/tutorials/WebSecurityConfig.java`
- `samples/tutorials/servlet-resource-server/src/main/resources/application-ssl.yml`
- `samples/tutorials/servlet-resource-server/src/main/resources/application.yml`
- `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`
- `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerApplicationTests.java`
- `samples/webflux-introspecting-default/pom.xml`
- `samples/webflux-introspecting-default/src/main/resources/application-ssl.yml`
- `samples/webflux-introspecting-default/src/main/resources/application.yml`
- `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`
- `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`
- `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/WebfluxIntrospectingDefaultTest.java`
- `samples/webflux-introspecting-oauthentication/pom.xml`
- `samples/webflux-introspecting-oauthentication/src/main/resources/application-ssl.yml`
- `samples/webflux-introspecting-oauthentication/src/main/resources/application.yml`
- `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`
- `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`
- `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/SampleApiIntegrationTests.java`
- `samples/webflux-jwt-default/pom.xml`
- `samples/webflux-jwt-default/src/main/resources/application-ssl.yml`
- `samples/webflux-jwt-default/src/main/resources/application.yml`
- `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`
- `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`
- `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/SampleApiIntegrationTests.java`
- `samples/webflux-jwt-oauthentication/pom.xml`
- `samples/webflux-jwt-oauthentication/src/main/resources/application-ssl.yml`
- `samples/webflux-jwt-oauthentication/src/main/resources/application.yml`
- `samples/webflux-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_oidcauthentication/GreetingControllerAnnotatedTest.java`
- `samples/webflux-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_oidcauthentication/SampleApiIntegrationTests.java`
- `samples/webmvc-introspecting-default/pom.xml`
- `samples/webmvc-introspecting-default/src/main/resources/application-ssl.yml`
- `samples/webmvc-introspecting-default/src/main/resources/application.yml`
- `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`
- `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`
- `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`
- `samples/webmvc-introspecting-oauthentication/pom.xml`
- `samples/webmvc-introspecting-oauthentication/src/main/resources/application-ssl.yml`
- `samples/webmvc-introspecting-oauthentication/src/main/resources/application.yml`
- `samples/webmvc-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/GreetingControllerAnnotatedTest.java`
- `samples/webmvc-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/SampleApiIntegrationTest.java`
- `samples/webmvc-jwt-default-jpa-authorities/pom.xml`
- `samples/webmvc-jwt-default-jpa-authorities/src/main/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/PersistedGrantedAuthoritiesRetriever.java`
- `samples/webmvc-jwt-default-jpa-authorities/src/main/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/PersistenceConfig.java`
- `samples/webmvc-jwt-default-jpa-authorities/src/main/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/UserAuthority.java`
- `samples/webmvc-jwt-default-jpa-authorities/src/main/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/UserAuthorityId.java`
- `samples/webmvc-jwt-default-jpa-authorities/src/main/resources/application-ssl.yml`
- `samples/webmvc-jwt-default-jpa-authorities/src/main/resources/application.yml`
- `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerAnnotatedTest.java`
- `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerFluentApiTest.java`
- `samples/webmvc-jwt-default-jpa-authorities/src/test/resources/application.yml`
- `samples/webmvc-jwt-default/pom.xml`
- `samples/webmvc-jwt-default/src/main/resources/application-ssl.yml`
- `samples/webmvc-jwt-default/src/main/resources/application.yml`
- `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`
- `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`
- `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`
- `samples/webmvc-jwt-oauthentication/pom.xml`
- `samples/webmvc-jwt-oauthentication/src/main/resources/application-ssl.yml`
- `samples/webmvc-jwt-oauthentication/src/main/resources/application.yml`
- `samples/webmvc-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/GreetingControllerAnnotatedTest.java`
- `samples/webmvc-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/SampleApiIntegrationTest.java`
- `spring-addons-oauth2-test/pom.xml`
- `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/AuthoritiesConverterNotAMockException.java`
- `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/OpenidClaimSetBuilder.java`
- `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/OpenidTokenBuilder.java`
- `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/annotations/InvalidClaimException.java`
- `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/annotations/InvalidJsonException.java`
- `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/test/support/web/ConversionFailedException.java`
- `spring-addons-oauth2/pom.xml`
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/ClaimSet.java`
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/ModifiableClaimSet.java`
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/OAuthentication.java`
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/OpenidClaimSet.java`
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/OpenidToken.java`
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/UnmodifiableClaimSet.java`
- `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/UnparsableClaimException.java`
- `spring-addons-starter-oidc-test/pom.xml`
- `spring-addons-starter-oidc-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/webflux/AuthenticationConfigurer.java`
- `spring-addons-starter-oidc-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/webmvc/AuthenticationRequestPostProcessor.java`
- `spring-addons-starter-oidc-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/webmvc/MockMvcPerformException.java`
- `spring-addons-starter-oidc/pom.xml`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/ConfigurableClaimSetAuthoritiesConverter.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/properties/InvalidRedirectionUriException.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/properties/MisconfiguredPostLoginUriException.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/properties/MisconfiguredPostLogoutUriException.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/properties/NotAConfiguredOpenidProviderException.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/properties/condition/HasPropertyPrefixCondition.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/properties/condition/bean/AuthenticationConverterMissingCondition.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/reactive/client/ReactiveSpringAddonsOidcClientWithLoginBeans.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/reactive/client/SpringAddonsServerOAuth2AuthorizationRequestResolver.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/reactive/resourceserver/ReactiveSpringAddonsOidcResourceServerBeans.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOAuth2AuthorizationRequestResolver.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOidcClientWithLoginBeans.java`
- `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/resourceserver/SpringAddonsOidcResourceServerBeans.java`
- `spring-addons-starter-oidc/src/test/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOAuth2AuthorizationRequestResolverTest.java`
- `spring-addons-starter-openapi/pom.xml`
- `spring-addons-starter-openapi/src/main/java/com/c4_soft/springaddons/openapi/MockHttpOutputMessage.java`
- `spring-addons-starter-openapi/src/main/java/com/c4_soft/springaddons/openapi/SpringReactiveEnumModelConverter.java`
- `spring-addons-starter-openapi/src/main/java/com/c4_soft/springaddons/openapi/SpringServletEnumModelConverter.java`
- `spring-addons-starter-recaptcha/pom.xml`
- `spring-addons-starter-recaptcha/src/main/java/com/c4_soft/springaddons/starter/recaptcha/ReCaptchaValidationException.java`
- `spring-addons-starter-recaptcha/src/main/java/com/c4_soft/springaddons/starter/recaptcha/V2ValidationResponseDto.java`
- `spring-addons-starter-recaptcha/src/main/java/com/c4_soft/springaddons/starter/recaptcha/V3ValidationResponseDto.java`
- `spring-addons-starter-recaptcha/src/test/resources/application-proxy.properties`
- `spring-addons-starter-recaptcha/src/test/resources/application.properties`
- `spring-addons-starter-rest/pom.xml`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/AbstractWebClientBuilderFactoryBean.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/HttpExchangeProxyFactoryBean.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/RestClientHttpExchangeProxyFactoryBean.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/RestConfigurationNotFoundException.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/RestMisconfigurationException.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/WebClientHttpExchangeProxyFactoryBean.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/reactive/ServerWebClientFactoryBean.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/reactive/SpringAddonsServerWebClientBeanDefinitionRegistryPostProcessor.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/RestClientBuilderFactoryBean.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/RestClientFactoryBean.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/ServletWebClientFactoryBean.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/SpringAddonsClientHttpRequestFactory.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/SpringAddonsRestClientBeanDefinitionRegistryPostProcessor.java`
- `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/SpringAddonsServletWebClientBeanDefinitionRegistryPostProcessor.java`

### Kept patches

1. **SPRING_SECURITY_7** for COMPILE C4MethodSecurityExpressionHandler.java (model call 2, attempt 1, US$0.05)
   - Files: `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/spring/C4MethodSecurityExpressionHandler.java`
   - Why: Security 7 changed createEvaluationContext to take Supplier<? extends Authentication>. Only the parameter types change, so the evaluation logic and security rules stay the same.
2. **SPRING_SECURITY_7** for COMPILE SpringAddonsMethodSecurityExpressionHandler.java (model call 4, attempt 1, US$0.04)
   - Files: `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/spring/SpringAddonsMethodSecurityExpressionHandler.java`
   - Why: Spring Security 7 changed the parameter to `Supplier<? extends Authentication>`. The override and the private helper now use that type; the logic is unchanged.
3. **MODULE_RELOCATION** for COMPILE SerializationHelper.java (model call 8, attempt 1, US$0.08)
   - Files: `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/test/support/web/SerializationHelper.java`
   - Why: Boot's HttpMessageConverters was deprecated in 4.0 and is likely gone in 4.2. Switched to Framework 7's Iterable `HttpMessageConverters`. Unverified against 4.2 docs: callers and bean wiring.

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 5 | US$0.09 |
| fix | 5 | US$0.28 |
| report | 1 | US$0.12 |
| **Total** | **11** | **US$0.48** |

83536 input and 7464 output tokens.

---

Run `20261207-122205-7145`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
