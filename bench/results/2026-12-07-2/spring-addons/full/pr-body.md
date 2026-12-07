## Spring Boot 3.5.3 to 4.2.0

Outcome: **PARTIAL** (every remaining error is blocked or reported). The build is not green yet: see "Needs a decision" below.

**PARTIAL**: the upgrade from Spring Boot 3.5.3 to 4.2.0 on branch `ferryman/boot4` stopped because every remaining error is blocked or reported, and 2 errors are left. The recipe changed 180 files (+953/−741), including all module and sample POMs. Three model patches handled the rest: `C4MethodSecurityExpressionHandler.java` and `SpringAddonsMethodSecurityExpressionHandler.java` now take Spring Security 7's `Supplier<? extends Authentication>` parameter, and `SerializationHelper.java` was adapted to the relocated `HttpMessageConverters`. The most important thing to check is test coverage: only 2 tests ran after the upgrade, compared with 416 before, and both failed. That means almost none of the recipe's security-related changes to the starters, test support and samples have been exercised. The blocked `ClasspathClaimsTest.java:52` failure suggests Spring Security 7 adds an extra authority to JWT authentications, and that could affect authority checks well beyond this one assertion.

Worth a second look:
- `SerializationHelper.java` now accepts `Iterable<HttpMessageConverter<?>>`, because the model judged Boot's `HttpMessageConverters` deprecated and possibly removed in 4.2. Confirm that this matches the actual 4.2.0 API.
- Find out why the test run collapsed from 416 to 2 tests before you trust any green result on this branch.

### What changed

- OpenRewrite recipe: 180 files, +953 -741
- SPRING_SECURITY_7: 2 patches in `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/spring/C4MethodSecurityExpressionHandler.java`, `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/spring/SpringAddonsMethodSecurityExpressionHandler.java`
  - Security 7 changed the overridden signature to `Supplier<? extends Authentication>`. Only the parameter types change; the evaluation logic is the same.
  - Spring Security 7 changed the parameter to `Supplier<? extends Authentication>`. Only the parameter types change; the evaluation logic stays the same.
- MODULE_RELOCATION: 1 patch in `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/test/support/web/SerializationHelper.java`
  - Boot's HttpMessageConverters moved and is deprecated (possibly removed in 4.2). Using `Iterable<HttpMessageConverter<?>>` accepts both Boot and Framework 7 converter containers.

### Review closely

- [ ] Security-related: `samples/oauth2-bff-reactive/src/main/java/com/c4soft/springaddons/samples/BffController.java`: recipe
- [ ] Security-related: `samples/oauth2-bff-servlet/src/main/java/com/c4soft/springaddons/samples/BffController.java`: recipe
- [ ] Security-related: `samples/tutorials/reactive-client/src/test/java/com/c4soft/springaddons/tutorials/ReactiveClientApplicationTest.java`: recipe
- [ ] Security-related: `samples/tutorials/reactive-resource-server/src/main/java/com/c4soft/springaddons/tutorials/WebSecurityConfig.java`: recipe
- [ ] Security-related: `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- [ ] Security-related: `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ReactiveResourceServerApplicationTests.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerMultitenantDynamicApplicationTests.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerWithAdditionalHeaderTests.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_introspection/src/main/java/com/c4soft/springaddons/tutorials/WebSecurityConfig.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_specialized_oauthentication/src/main/java/com/c4soft/springaddons/tutorials/ProxiesAuthentication.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_specialized_oauthentication/src/main/java/com/c4soft/springaddons/tutorials/ProxiesToken.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOidcAuthenticationApplicationTests.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithUiApplicationTests.java`: recipe
- [ ] Security-related: `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/api/ApiControllerTest.java`: recipe
- [ ] Security-related: `samples/tutorials/servlet-client/src/test/java/com/c4soft/springaddons/tutorials/ServletClientApplicationTests.java`: recipe
- [ ] Security-related: `samples/tutorials/servlet-resource-server/src/main/java/com/c4soft/springaddons/tutorials/WebSecurityConfig.java`: recipe
- [ ] Security-related: `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe
- [ ] Security-related: `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerApplicationTests.java`: recipe
- [ ] Security-related: `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- [ ] Security-related: `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- [ ] Security-related: `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- [ ] Security-related: `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- [ ] Security-related: `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/SampleApiIntegrationTests.java`: recipe
- [ ] Security-related: `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- [ ] Security-related: `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- [ ] Security-related: `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- [ ] Security-related: `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- [ ] Security-related: `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`: recipe
- [ ] Security-related: `samples/webmvc-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/GreetingControllerAnnotatedTest.java`: recipe
- [ ] Security-related: `samples/webmvc-jwt-default-jpa-authorities/src/main/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/PersistedGrantedAuthoritiesRetriever.java`: recipe
- [ ] Security-related: `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerAnnotatedTest.java`: recipe
- [ ] Security-related: `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerFluentApiTest.java`: recipe
- [ ] Security-related: `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe
- [ ] Security-related: `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe
- [ ] Security-related: `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`: recipe
- [ ] Security-related: `samples/webmvc-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/SampleApiIntegrationTest.java`: recipe
- [ ] Security-related: `spring-addons-oauth2-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/OpenidClaimSetBuilder.java`: recipe
- [ ] Security-related: `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/OAuthentication.java`: recipe
- [ ] Security-related: `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/OpenidClaimSet.java`: recipe
- [ ] Security-related: `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/OpenidToken.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/webflux/AuthenticationConfigurer.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc-test/src/main/java/com/c4_soft/springaddons/security/oauth2/test/webmvc/AuthenticationRequestPostProcessor.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/ConfigurableClaimSetAuthoritiesConverter.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/properties/condition/bean/AuthenticationConverterMissingCondition.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/reactive/client/ReactiveSpringAddonsOidcClientWithLoginBeans.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/reactive/client/SpringAddonsServerOAuth2AuthorizationRequestResolver.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/reactive/resourceserver/ReactiveSpringAddonsOidcResourceServerBeans.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOAuth2AuthorizationRequestResolver.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOidcClientWithLoginBeans.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc/src/main/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/resourceserver/SpringAddonsOidcResourceServerBeans.java`: recipe
- [ ] Security-related: `spring-addons-starter-oidc/src/test/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOAuth2AuthorizationRequestResolverTest.java`: recipe
- [ ] Security-related: `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/reactive/ServerWebClientFactoryBean.java`: recipe
- [ ] Security-related: `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/RestClientBuilderFactoryBean.java`: recipe
- [ ] Security-related: `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/RestClientFactoryBean.java`: recipe
- [ ] Security-related: `spring-addons-starter-rest/src/main/java/com/c4_soft/springaddons/rest/synchronised/ServletWebClientFactoryBean.java`: recipe
- [ ] Security-related: `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/spring/C4MethodSecurityExpressionHandler.java`: patch (call 2, SPRING_SECURITY_7)
- [ ] Security-related: `spring-addons-oauth2/src/main/java/com/c4_soft/springaddons/security/oidc/spring/SpringAddonsMethodSecurityExpressionHandler.java`: patch (call 4, SPRING_SECURITY_7)
- [ ] pom.xml: `pom.xml`: recipe
- [ ] pom.xml: `samples/oauth2-bff-reactive/pom.xml`: recipe
- [ ] pom.xml: `samples/oauth2-bff-servlet/pom.xml`: recipe
- [ ] pom.xml: `samples/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/reactive-client/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/reactive-resource-server/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/resource-server_multitenant_dynamic/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/resource-server_with_additional-header/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/resource-server_with_introspection/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/resource-server_with_oauthentication/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/resource-server_with_specialized_oauthentication/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/resource-server_with_ui/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/servlet-client/pom.xml`: recipe
- [ ] pom.xml: `samples/tutorials/servlet-resource-server/pom.xml`: recipe
- [ ] pom.xml: `samples/webflux-introspecting-default/pom.xml`: recipe
- [ ] pom.xml: `samples/webflux-introspecting-oauthentication/pom.xml`: recipe
- [ ] pom.xml: `samples/webflux-jwt-default/pom.xml`: recipe
- [ ] pom.xml: `samples/webflux-jwt-oauthentication/pom.xml`: recipe
- [ ] pom.xml: `samples/webmvc-introspecting-default/pom.xml`: recipe
- [ ] pom.xml: `samples/webmvc-introspecting-oauthentication/pom.xml`: recipe
- [ ] pom.xml: `samples/webmvc-jwt-default-jpa-authorities/pom.xml`: recipe
- [ ] pom.xml: `samples/webmvc-jwt-default/pom.xml`: recipe
- [ ] pom.xml: `samples/webmvc-jwt-oauthentication/pom.xml`: recipe
- [ ] pom.xml: `spring-addons-oauth2-test/pom.xml`: recipe
- [ ] pom.xml: `spring-addons-oauth2/pom.xml`: recipe
- [ ] pom.xml: `spring-addons-starter-oidc-test/pom.xml`: recipe
- [ ] pom.xml: `spring-addons-starter-oidc/pom.xml`: recipe
- [ ] pom.xml: `spring-addons-starter-openapi/pom.xml`: recipe
- [ ] pom.xml: `spring-addons-starter-recaptcha/pom.xml`: recipe
- [ ] pom.xml: `spring-addons-starter-rest/pom.xml`: recipe
- [ ] Test file: `samples/tutorials/reactive-client/src/test/java/com/c4soft/springaddons/tutorials/ReactiveClientApplicationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/reactive-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ReactiveResourceServerApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_multitenant_dynamic/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerMultitenantDynamicApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_additional-header/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerWithAdditionalHeaderTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_introspection/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOAuthenticationApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_specialized_oauthentication/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithOidcAuthenticationApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/ResourceServerWithUiApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/resource-server_with_ui/src/test/java/com/c4soft/springaddons/tutorials/api/ApiControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/servlet-client/src/test/java/com/c4soft/springaddons/tutorials/ServletClientApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/GreetingControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/tutorials/servlet-resource-server/src/test/java/com/c4soft/springaddons/tutorials/ServletResourceServerApplicationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/WebfluxIntrospectingDefaultTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/SampleApiIntegrationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webflux_jwtauthenticationtoken/SampleApiIntegrationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_oidcauthentication/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webflux-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webflux_oidcauthentication/SampleApiIntegrationTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-introspecting-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-introspecting-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/SampleApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-jwt-default-jpa-authorities/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken_jpa_authorities/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-jwt-default-jpa-authorities/src/test/resources/application.yml`: recipe
- [ ] Test file: `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/GreetingControllerFluentApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-jwt-default/src/test/java/com/c4_soft/springaddons/samples/webmvc_jwtauthenticationtoken/SampleApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/GreetingControllerAnnotatedTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `samples/webmvc-jwt-oauthentication/src/test/java/com/c4_soft/springaddons/samples/webmvc_oidcauthentication/SampleApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `spring-addons-starter-oidc/src/test/java/com/c4_soft/springaddons/security/oidc/starter/synchronised/client/SpringAddonsOAuth2AuthorizationRequestResolverTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `spring-addons-starter-recaptcha/src/test/resources/application-proxy.properties`: recipe
- [ ] Test file: `spring-addons-starter-recaptcha/src/test/resources/application.properties`: recipe

### Needs a decision

- [ ] **TEST ClasspathClaimsTest.java:52**: model says a person must decide: Spring Security 7 appears to add a third authority to the JWT authentication, probably a factor authority such as `FACTOR_BEARER`. The fix would change either the `size() == 2` assertion or library code outside my editable files. Options:
  1. Update both assertions to expect 3, or check specific authorities instead.
  2. Change the `@WithMockJwtAuth` authority conversion so it drops factor authorities.

### Tests

Executed (run minus skipped): 416 before, 2 after; 2 failure(s), 0 error(s) after.

---

Generated by Ferryman (run `20261207-140630-b38f`, 9 model call(s), US$0.42). The full report is `report.md` in the run folder.
