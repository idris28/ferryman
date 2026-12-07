# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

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

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/org/cloudfoundry/promregator/websecurity/SecurityConfig.java`: recipe, patch (call 29, SPRING_SECURITY_7)

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe, patch (call 2, BUILD_CONFIG)

### Test file

Check that every test still checks what it did before.

- `src/test/java/org/cloudfoundry/promregator/JUnitTestUtils.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/auth/BasicAuthenticationEnricherTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/auth/OAuth2XSUAAEnricherTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/cache/CaffeineAsyncLoadingTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/endpoint/LabelEnrichmentMockedMetricsEndpointSpringApplication.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/endpoint/MockedAppInstanceScannerEndpointSpringApplication.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/endpoint/MockedMetricsEndpointSpringApplication.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/endpoint/NoTargetsConfiguredSpringApplication.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/endpoint/PromregatorMetricsEndpointTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/fetcher/CFMetricsFetcherContentTypeTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/fetcher/MetricsFetcherTest.java`: recipe; TestGuard: removes or changes a check: T.assertEquals("/metrics", httpget.getURI().getPath());
- `src/test/java/org/cloudfoundry/promregator/lifecycle/InstanceLifecycleHandlerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/cloudfoundry/promregator/rewrite/MetricSetMergerTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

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

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 200 | none |
| Run / failures / errors / skipped | 200 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 30 | +153 -148 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: BUILD_CONFIG (1 patch) | 1 | +2 -1 |
| Fix loop: UNKNOWN (5 patches) | 5 | +15 -12 |
| Fix loop: MODULE_RELOCATION (1 patch) | 1 | +3 -3 |
| Fix loop: SPRING_SECURITY_7 (1 patch) | 1 | +5 -5 |

### Recipe

- `pom.xml`
- `src/main/java/org/cloudfoundry/promregator/auth/AuthenticationEnricher.java`
- `src/main/java/org/cloudfoundry/promregator/auth/BasicAuthenticationEnricher.java`
- `src/main/java/org/cloudfoundry/promregator/auth/NullEnricher.java`
- `src/main/java/org/cloudfoundry/promregator/auth/OAuth2XSUAAEnricher.java`
- `src/main/java/org/cloudfoundry/promregator/auth/PromregatorHttpClientFactory.java`
- `src/main/java/org/cloudfoundry/promregator/cfaccessor/CFAccessorCacheCaffeine.java`
- `src/main/java/org/cloudfoundry/promregator/cfaccessor/ReactiveCFAccessorImpl.java`
- `src/main/java/org/cloudfoundry/promregator/config/Target.java`
- `src/main/java/org/cloudfoundry/promregator/endpoint/PromregatorMetricsEndpoint.java`
- `src/main/java/org/cloudfoundry/promregator/endpoint/SingleTargetMetricsEndpoint.java`
- `src/main/java/org/cloudfoundry/promregator/fetcher/CFMetricsFetcher.java`
- `src/main/java/org/cloudfoundry/promregator/fetcher/MetricsFetcherSimulator.java`
- `src/main/java/org/cloudfoundry/promregator/internalmetrics/InternalMetrics.java`
- `src/main/java/org/cloudfoundry/promregator/rewrite/GenericMetricFamilySamplesPrefixRewriter.java`
- `src/main/java/org/cloudfoundry/promregator/springconfig/ErrorSpringConfiguration.java`
- `src/main/java/org/cloudfoundry/promregator/websecurity/SecurityConfig.java`
- `src/test/java/org/cloudfoundry/promregator/JUnitTestUtils.java`
- `src/test/java/org/cloudfoundry/promregator/auth/BasicAuthenticationEnricherTest.java`
- `src/test/java/org/cloudfoundry/promregator/auth/OAuth2XSUAAEnricherTest.java`
- `src/test/java/org/cloudfoundry/promregator/cache/CaffeineAsyncLoadingTest.java`
- `src/test/java/org/cloudfoundry/promregator/endpoint/LabelEnrichmentMockedMetricsEndpointSpringApplication.java`
- `src/test/java/org/cloudfoundry/promregator/endpoint/MockedAppInstanceScannerEndpointSpringApplication.java`
- `src/test/java/org/cloudfoundry/promregator/endpoint/MockedMetricsEndpointSpringApplication.java`
- `src/test/java/org/cloudfoundry/promregator/endpoint/NoTargetsConfiguredSpringApplication.java`
- `src/test/java/org/cloudfoundry/promregator/endpoint/PromregatorMetricsEndpointTest.java`
- `src/test/java/org/cloudfoundry/promregator/fetcher/CFMetricsFetcherContentTypeTest.java`
- `src/test/java/org/cloudfoundry/promregator/fetcher/MetricsFetcherTest.java`
- `src/test/java/org/cloudfoundry/promregator/lifecycle/InstanceLifecycleHandlerTest.java`
- `src/test/java/org/cloudfoundry/promregator/rewrite/MetricSetMergerTest.java`

### Kept patches

1. **BUILD_CONFIG** for OTHER (model call 2, attempt 1, US$0.06)
   - Files: `pom.xml`
   - Why: Kotlin 2.4 reads each `<arg>` as one flag, so the combined arg failed; split it into separate args, same flags, same order.
2. **UNKNOWN** for COMPILE InternalMetrics.java (model call 4, attempt 1, US$0.03)
   - Files: `src/main/java/org/cloudfoundry/promregator/internalmetrics/InternalMetrics.java`
   - Why: The recipe swapped in PrometheusRegistry, which is not on the classpath. This class still uses simpleclient collectors, so it reverts to simpleclient's CollectorRegistry.
3. **UNKNOWN** for COMPILE PromregatorMetricsEndpoint.java (model call 6, attempt 1, US$0.05)
   - Files: `src/main/java/org/cloudfoundry/promregator/endpoint/PromregatorMetricsEndpoint.java`
   - Why: The recipe swapped in PrometheusRegistry, which is not on the classpath. This restores simpleclient CollectorRegistry and uses the existing HashMap overload, avoiding PrometheusRegistry.
4. **UNKNOWN** for COMPILE GenericMetricFamilySamplesPrefixRewriter.java (model call 8, attempt 1, US$0.03)
   - Files: `src/main/java/org/cloudfoundry/promregator/rewrite/GenericMetricFamilySamplesPrefixRewriter.java`
   - Why: The recipe wrongly swapped in PrometheusRegistry. This code still uses simpleclient's `Enumeration<MetricFamilySamples>` API, so restoring simpleclient's CollectorRegistry fixes it.
5. **UNKNOWN** for COMPILE SingleTargetMetricsEndpoint.java (model call 10, attempt 1, US$0.08)
   - Files: `src/main/java/org/cloudfoundry/promregator/endpoint/SingleTargetMetricsEndpoint.java`
   - Why: The recipe swapped in the 1.x `PrometheusRegistry`, which is not on the classpath. The code still uses simpleclient `Gauge` and the rewriter, which both expect `CollectorRegistry`.
6. **MODULE_RELOCATION** for COMPILE ErrorSpringConfiguration.java (model call 12, attempt 1, US$0.10)
   - Files: `src/main/java/org/cloudfoundry/promregator/springconfig/ErrorSpringConfiguration.java`
   - Why: I believe Boot 4 moved ErrorPage, ErrorPageRegistrar and ErrorPageRegistry to org.springframework.boot.web.error; check against the 4.2 API docs. No new starter, since spring-boot-starter-webmvc already provides them.
7. **UNKNOWN** for COMPILE PromregatorHttpClientFactory.java (model call 27, attempt 1, US$0.04)
   - Files: `src/main/java/org/cloudfoundry/promregator/auth/PromregatorHttpClientFactory.java`
   - Why: HttpClient 5's HttpClientBuilder has no setSSLContext. The TLS setup now goes through a connection manager, using a TLS strategy built from the same SSLContext.
8. **SPRING_SECURITY_7** for COMPILE SecurityConfig.java (model call 29, attempt 1, US$0.04)
   - Files: `src/main/java/org/cloudfoundry/promregator/websecurity/SecurityConfig.java`
   - Why: Spring Security 7 removed `and()`. We now configure the same shared AuthenticationManagerBuilder and build it directly. Behaviour is identical and access is not widened.

## Errors left

5 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 13 | US$0.24 |
| fix | 16 | US$0.82 |
| report | 1 | US$0.05 |
| **Total** | **30** | **US$1.11** |

145254 input and 26408 output tokens.

---

Run `20261207-113913-65d3`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
