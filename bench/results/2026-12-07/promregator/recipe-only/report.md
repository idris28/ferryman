# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/org/cloudfoundry/promregator/websecurity/SecurityConfig.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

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

None.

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

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-113835-7eaf`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
