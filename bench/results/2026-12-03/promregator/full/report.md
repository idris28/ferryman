# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This upgrade from Spring Boot 3.5.9 to 4.2.0 is BLOCKED: the run stopped because every remaining error is blocked or reported. Two build errors are left, one of them from `org.jetbrains.kotlin:kotlin-maven-plugin:2.4.21:compile`, and neither has a project file the tool could edit without `--allow-build-edits`. The recipe changed 30 files on branch `ferryman/boot4` (153 lines added, 148 deleted), including `pom.xml`, main sources such as `SecurityConfig.java` and the auth enrichers, and 13 test files. The tests were not run after the change because the build does not compile, so there is no evidence yet that the 200 tests that passed before still pass. The most important check is the security configuration change in `src/main/java/org/cloudfoundry/promregator/websecurity/SecurityConfig.java`, because no test result covers it.

Worth a second look:
- TestGuard flagged `src/test/java/org/cloudfoundry/promregator/fetcher/MetricsFetcherTest.java` because the recipe removes or changes the check `T.assertEquals("/metrics", httpget.getURI().getPath());`.
- Check the `pom.xml` changes against the Kotlin compile failure, since that is where the blocked build error is most likely to be resolved.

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

- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER org.jetbrains.kotlin:kotlin-maven-plugin:2.4.21:compile**: no project file to edit for this error (some files need --allow-build-edits)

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

| Step | Calls | Cost |
|---|---|---|
| classify | 2 | US$0.02 |
| report | 1 | US$0.02 |
| **Total** | **3** | **US$0.04** |

7430 input and 603 output tokens.

---

Run `20261203-051638-21f0`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
