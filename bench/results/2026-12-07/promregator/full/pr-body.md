## Spring Boot 3.5.9 to 4.2.0

Outcome: **PARTIAL** (every remaining error is blocked or reported). The build is not green yet: see "Needs a decision" below.

**PARTIAL**: the upgrade from Spring Boot 3.5.9 to 4.2.0 stopped because every remaining error is blocked or reported. Five compile errors remain in `OAuth2XSUAAEnricher.java` and `PromregatorHttpClientFactory.java`, all caused by SAP token-client still expecting Apache HttpClient 4, which is no longer on the classpath. Since the build does not compile, no tests ran after the upgrade, against 200 passing before.

The recipe changed 30 files. Eight follow-up patches, costing US$1.06 in model calls, made the following fixes:

- **Prometheus imports:** reverted the recipe's `PrometheusRegistry` swap back to simpleclient's `CollectorRegistry` in four classes.
- **Error pages:** moved the error-page imports in `ErrorSpringConfiguration.java`.
- **HTTP client:** reworked TLS setup for HttpClient 5.
- **Security:** rewrote `SecurityConfig.java` for Spring Security 7.
- **Build:** split a Kotlin compiler arg in `pom.xml`.

The most important thing to check is `SecurityConfig.java`. Both the recipe and a patch changed how the authentication manager is built, and no post-upgrade test run exists to confirm that access rules are unchanged.

Worth a second look:
- TestGuard flagged that `MetricsFetcherTest.java` removes or changes the check `T.assertEquals("/metrics", httpget.getURI().getPath());`.
- The new error-page package in `ErrorSpringConfiguration.java` is the model's stated belief and has not been verified against the 4.2 API docs.

### What changed

- OpenRewrite recipe: 30 files, +153 -148
- BUILD_CONFIG: 1 patch in `pom.xml`
  - Kotlin 2.4 reads each `<arg>` as one flag, so the combined arg failed; split it into separate args, same flags, same order.
- UNKNOWN: 5 patches in `src/main/java/org/cloudfoundry/promregator/internalmetrics/InternalMetrics.java`, `src/main/java/org/cloudfoundry/promregator/endpoint/PromregatorMetricsEndpoint.java`, `src/main/java/org/cloudfoundry/promregator/rewrite/GenericMetricFamilySamplesPrefixRewriter.java`, `src/main/java/org/cloudfoundry/promregator/endpoint/SingleTargetMetricsEndpoint.java`, `src/main/java/org/cloudfoundry/promregator/auth/PromregatorHttpClientFactory.java`
  - The recipe swapped in PrometheusRegistry, which is not on the classpath. This class still uses simpleclient collectors, so it reverts to simpleclient's CollectorRegistry.
  - The recipe swapped in PrometheusRegistry, which is not on the classpath. This restores simpleclient CollectorRegistry and uses the existing HashMap overload, avoiding PrometheusRegistry.
  - The recipe wrongly swapped in PrometheusRegistry. This code still uses simpleclient's `Enumeration<MetricFamilySamples>` API, so restoring simpleclient's CollectorRegistry fixes it.
  - The recipe swapped in the 1.x `PrometheusRegistry`, which is not on the classpath. The code still uses simpleclient `Gauge` and the rewriter, which both expect `CollectorRegistry`.
  - HttpClient 5's HttpClientBuilder has no setSSLContext. The TLS setup now goes through a connection manager, using a TLS strategy built from the same SSLContext.
- MODULE_RELOCATION: 1 patch in `src/main/java/org/cloudfoundry/promregator/springconfig/ErrorSpringConfiguration.java`
  - I believe Boot 4 moved ErrorPage, ErrorPageRegistrar and ErrorPageRegistry to org.springframework.boot.web.error; check against the 4.2 API docs. No new starter, since spring-boot-starter-webmvc already provides them.
- SPRING_SECURITY_7: 1 patch in `src/main/java/org/cloudfoundry/promregator/websecurity/SecurityConfig.java`
  - Spring Security 7 removed `and()`. We now configure the same shared AuthenticationManagerBuilder and build it directly. Behaviour is identical and access is not widened.

### Review closely

- [ ] Security-related: `src/main/java/org/cloudfoundry/promregator/websecurity/SecurityConfig.java`: recipe, patch (call 29, SPRING_SECURITY_7)
- [ ] pom.xml: `pom.xml`: recipe, patch (call 2, BUILD_CONFIG)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/JUnitTestUtils.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/auth/BasicAuthenticationEnricherTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/auth/OAuth2XSUAAEnricherTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/cache/CaffeineAsyncLoadingTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/endpoint/LabelEnrichmentMockedMetricsEndpointSpringApplication.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/endpoint/MockedAppInstanceScannerEndpointSpringApplication.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/endpoint/MockedMetricsEndpointSpringApplication.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/endpoint/NoTargetsConfiguredSpringApplication.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/endpoint/PromregatorMetricsEndpointTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/fetcher/CFMetricsFetcherContentTypeTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/fetcher/MetricsFetcherTest.java`: recipe; TestGuard: removes or changes a check: T.assertEquals("/metrics", httpget.getURI().getPath());
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/lifecycle/InstanceLifecycleHandlerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/cloudfoundry/promregator/rewrite/MetricSetMergerTest.java`: recipe; assertions unchanged (checked by TestGuard)

### Needs a decision

- [ ] **COMPILE OAuth2XSUAAEnricher.java:44**: model says a person must decide: SAP token-client's `HttpClientFactory` and `DefaultOAuth2TokenService` still use Apache HttpClient 4. That library is no longer on the classpath, and pom edits are not allowed here. Options:
  1. Add `org.apache.httpcomponents:httpclient` 4.x to pom.xml and restore the `org.apache.http` imports.
  2. Upgrade the SAP security library to a version that supports HttpClient 5.
  3. Rewrite token retrieval with a Spring `RestTemplate` and hc5, including mTLS setup.
- [ ] **COMPILE OAuth2XSUAAEnricher.java:45**: model says a person must decide: The SAP security library's `HttpClientFactory` and `DefaultOAuth2TokenService` apparently disagree on Apache HttpClient generations (4 vs 5). I can't confirm a valid constructor or replacement without the library's API. Options:
  1. Upgrade com.sap.cloud.security to a version whose token service accepts HttpClient 5.
  2. Pin a compatible httpclient4 and revert the import.
  3. Switch to another `OAuth2TokenService` implementation.
- [ ] **COMPILE PromregatorHttpClientFactory.java:22**: model says a person must decide: SAP `HttpClientFactory.createClient(ClientIdentity)` expects a return type this classpath cannot satisfy. Apache HttpClient 4 (`org.apache.http`) is missing, and pom edits are not allowed here. A person must choose one of:
  1. Add an explicit `org.apache.httpcomponents:httpclient` 4.x dependency.
  2. Upgrade the SAP `token-client` to a version whose factory interface matches HttpClient 5.
  3. Remove the custom factory.
- [ ] **COMPILE PromregatorHttpClientFactory.java:34**: model says a person must decide: The SAP `token-client` `HttpClientFactory` interface expects a different `CloseableHttpClient` type. The HttpClient 4 (`org.apache.http`) classes are not on the classpath, and pom edits are not allowed here. A person must choose one of these:
  1. Add `org.apache.httpcomponents:httpclient` 4.x to the pom.
  2. Move to a SAP java-security version that uses HttpClient 5.
  3. Remove the custom factory.
- [ ] **COMPILE PromregatorHttpClientFactory.java:33**: model says a person must decide: The SAP `HttpClientFactory` on the classpath no longer declares `createClient(ClientIdentity)`. The class still uses Apache HttpClient 5 types. I can't see the library's new API. Removing `@Override` would compile, but the factory might be silently ignored. Options:
  1. Pin a cloud-security library version whose interface matches.
  2. Rewrite the factory against the library's new API.
  3. Drop the custom factory.

### Tests

Executed (run minus skipped): 200 before, none after.

---

Generated by Ferryman (run `20261207-113913-65d3`, 30 model call(s), US$1.11). The full report is `report.md` in the run folder.
