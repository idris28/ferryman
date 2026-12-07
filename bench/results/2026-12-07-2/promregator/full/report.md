# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This run is PARTIAL: the Spring Boot upgrade from 3.5.9 to 4.2.0 stopped because every remaining error is blocked or reported, leaving 5 compile errors and no test run after the change (200 tests passed before). The recipe changed 30 files, and eight follow-up patches fixed the build. Four of those patches put simpleclient's `CollectorRegistry` back in `InternalMetrics.java`, `PromregatorMetricsEndpoint.java`, `GenericMetricFamilySamplesPrefixRewriter.java` and `SingleTargetMetricsEndpoint.java`, because the recipe had swapped in `PrometheusRegistry`, which is not on the classpath. The other patches handled the Boot 4 error-page package move, Spring Security 7's removal of `and()`, HttpClient 5's SSL setup and a Kotlin compiler-flag split. The most important thing to check is the SAP token-client dependency. All five blocked errors in `OAuth2XSUAAEnricher.java` and `PromregatorHttpClientFactory.java` come from that library expecting Apache HttpClient 4, which is no longer on the classpath. Until someone chooses a dependency direction, the branch does not compile and none of the changes have been tested.

Worth a second look:
- TestGuard flagged that the recipe removes or changes the check `T.assertEquals("/metrics", httpget.getURI().getPath());` in `MetricsFetcherTest.java`.
- `SecurityConfig.java` was changed by both the recipe and the Spring Security 7 patch, and no tests have run against it.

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

- [ ] **COMPILE OAuth2XSUAAEnricher.java:44**: model says a person must decide: The SAP token-client 2.x API (`HttpClientFactory`, `DefaultOAuth2TokenService`) needs Apache HttpClient 4. That library is no longer on the classpath, probably because the recipe migrated it to HttpClient 5. pom edits are not allowed here, so a person must choose:
  1. Re-add `org.apache.httpcomponents:httpclient` 4.x and revert the import.
  2. Upgrade the SAP java-security token-client to 3.x and migrate to `SecurityHttpClient`.
- [ ] **COMPILE OAuth2XSUAAEnricher.java:45**: model says a person must decide: The `DefaultOAuth2TokenService` constructor in the SAP java-security token-client on the classpath doesn't accept this HttpClient 5 client. Its signature can't be determined from here, and pom edits aren't allowed. Options:
  1. Align the token-client version with Apache HttpClient 5.
  2. Re-add HttpClient 4 for SAP.
  3. Switch to the library's new HTTP-client abstraction.
- [ ] **COMPILE PromregatorHttpClientFactory.java:22**: model says a person must decide: The SAP `HttpClientFactory` probably expects Apache HttpClient 4's `CloseableHttpClient`. HttpClient 4 is no longer on the classpath, and pom edits are not allowed. A person should choose one of these:
  1. Add `org.apache.httpcomponents:httpclient` 4.x explicitly.
  2. Upgrade the SAP `com.sap.cloud.security` libraries to a version built on HttpClient 5.
  3. Remove the custom factory and use the SAP default.
- [ ] **COMPILE PromregatorHttpClientFactory.java:34**: model says a person must decide: SAP `HttpClientFactory.createClient` returns Apache HttpClient 4 `CloseableHttpClient`. That library (`org.apache.http`) is no longer on the classpath, and pom edits aren't allowed. A person must choose one of these options:
  1. Add an explicit `org.apache.httpcomponents:httpclient` 4.x dependency.
  2. Upgrade the SAP security library to a version whose factory uses HttpClient 5.
  3. Drop the custom factory.
- [ ] **COMPILE PromregatorHttpClientFactory.java:33**: model says a person must decide: The SAP `com.sap.cloud.security.client.HttpClientFactory` interface no longer declares `createClient(ClientIdentity)` with this signature. Its Apache HttpClient type differs from the migrated hc5 imports, or the method was dropped. Deleting `@Override` would compile but silently stop using this factory. Options:
  1. pin a SAP security version matching hc5;
  2. revert this class to HttpClient 4 types;
  3. port to the library's new client-provider API.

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
| Fix loop: UNKNOWN (5 patches) | 5 | +13 -10 |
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
   - Why: Kotlin 2.4 rejects two flags in one `<arg>`. Splitting them into one `<arg>` per flag keeps the same flags in the same order.
2. **UNKNOWN** for COMPILE InternalMetrics.java (model call 4, attempt 1, US$0.03)
   - Files: `src/main/java/org/cloudfoundry/promregator/internalmetrics/InternalMetrics.java`
   - Why: The recipe swapped in PrometheusRegistry, which is not on the classpath. This class still uses simpleclient's Collector, so it should keep simpleclient's CollectorRegistry.
3. **UNKNOWN** for COMPILE PromregatorMetricsEndpoint.java (model call 6, attempt 1, US$0.05)
   - Files: `src/main/java/org/cloudfoundry/promregator/endpoint/PromregatorMetricsEndpoint.java`
   - Why: Only the simpleclient library is on the classpath, not Prometheus 1.x. This restores `CollectorRegistry.defaultRegistry` and uses the existing HashMap overload, avoiding `PrometheusRegistry`.
4. **UNKNOWN** for COMPILE GenericMetricFamilySamplesPrefixRewriter.java (model call 8, attempt 1, US$0.03)
   - Files: `src/main/java/org/cloudfoundry/promregator/rewrite/GenericMetricFamilySamplesPrefixRewriter.java`
   - Why: The recipe swapped in PrometheusRegistry, which is not on the classpath. `metricFamilySamples()` returning simpleclient samples exists only on the simpleclient `CollectorRegistry`, so restore it.
5. **UNKNOWN** for COMPILE SingleTargetMetricsEndpoint.java (model call 10, attempt 1, US$0.08)
   - Files: `src/main/java/org/cloudfoundry/promregator/endpoint/SingleTargetMetricsEndpoint.java`
   - Why: The recipe swapped in a PrometheusRegistry class that isn't on the classpath. Restored the simpleclient CollectorRegistry that the Gauge API and GenericMetricFamilySamplesPrefixRewriter require.
6. **MODULE_RELOCATION** for COMPILE ErrorSpringConfiguration.java (model call 12, attempt 1, US$0.08)
   - Files: `src/main/java/org/cloudfoundry/promregator/springconfig/ErrorSpringConfiguration.java`
   - Why: Boot 4 moved ErrorPage, ErrorPageRegistrar and ErrorPageRegistry into `org.springframework.boot.web.error`. The webmvc starter already supplies spring-boot-web-server, so no new starter is needed.
7. **UNKNOWN** for COMPILE PromregatorHttpClientFactory.java (model call 27, attempt 1, US$0.04)
   - Files: `src/main/java/org/cloudfoundry/promregator/auth/PromregatorHttpClientFactory.java`
   - Why: HttpClient 5's HttpClientBuilder has no SSL setters. The SSL socket factory now goes on the connection manager via PoolingHttpClientConnectionManagerBuilder.
8. **SPRING_SECURITY_7** for COMPILE SecurityConfig.java (model call 29, attempt 1, US$0.04)
   - Files: `src/main/java/org/cloudfoundry/promregator/websecurity/SecurityConfig.java`
   - Why: Spring Security 7 removed `SecurityConfigurerAdapter.and()`. This keeps the builder in a local variable and builds it directly, with the same user details service and encoder.

## Errors left

5 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 13 | US$0.24 |
| fix | 16 | US$0.79 |
| report | 1 | US$0.04 |
| **Total** | **30** | **US$1.07** |

143789 input and 24587 output tokens.

---

Run `20261207-133114-b36e`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
