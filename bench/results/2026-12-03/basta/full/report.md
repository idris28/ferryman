# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.12 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

**PARTIAL:** the upgrade from Spring Boot 3.5.12 to 4.2.0 on branch `ferryman/boot4` stopped because every remaining error is blocked or reported, and 22 test errors remain. The bulk of the change is the recipe's edit of 47 files, plus eight model fixes for compile errors, covering:
- txw2 `@XmlElement` imports removed from `ModelEntityDO.java`, `ResultDO.java` and `UserDO.java`
- the move of `HibernateExceptionTranslator` to `org.springframework.orm.jpa.hibernate`
- Jackson 3 adjustments in `RestClient.java` and `ValidationHelper.java`
- a `UrlHandlerFilter` that replaces the removed `setUseTrailingSlashMatch`

The most important thing to check is how much of the suite actually ran. Only 151 of the 286 previously executed tests ran, likely because the `junit-jupiter.version=5.12.1` pin is blocked pending a decision, so most of this branch's behaviour is unverified by tests.

Worth a second look:
- Two separate fixes added trailing-slash handling, one in `SpringConfig.java` and one in `SpringDbConfig.java`, and their explanations disagree. One says the `UrlHandlerFilter` runs after security and the other says it runs at highest precedence, so check whether there are now two filters and where each sits relative to security.
- TestGuard reports that the recipe removed or changed assertions in many test files, including `OrderStatusTest.java`, `OrderRepositoryTest.java` and `AbstractRestServiceTest.java`, so a passing run would not prove those checks still hold.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/test/java/no/nav/aura/basta/rest/AbstractRestServiceTest.java`: recipe
- `src/test/java/no/nav/aura/basta/rest/bigip/BigIPOrderRestServiceTest.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/no/nav/aura/basta/ConvertersTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(T.fasitPlatformTypeEnumFrom(T.T), equalTo(T.T));
- `src/test/java/no/nav/aura/basta/StandaloneBastaJettyRunner.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/backend/BigIPClientSetupTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/backend/FasitRestClientTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/backend/OrderStatusTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(T.abbreviateExceptionMessage(e).length(), is(160));
- `src/test/java/no/nav/aura/basta/backend/vmware/orchestrator/OrchestratorUtilTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(hostnames, T.containsInAnyOrder("host1", "host2", "host3"));
- `src/test/java/no/nav/aura/basta/backend/vmware/orchestrator/VmOrderHandlerTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(failedOrder.getStatus(), is(T.T));
- `src/test/java/no/nav/aura/basta/domain/MapOperationsTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(map.get("balle"), is(nullValue()));
- `src/test/java/no/nav/aura/basta/domain/input/mq/MqOrderInputTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat("norske bokstaver", input.generateDescription(new T("a123123123", "Bæ bø", new T<>(), false)), not(containsString("bø")));
- `src/test/java/no/nav/aura/basta/domain/result/vm/VMOrderResultTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(results.size(), is(3));
- `src/test/java/no/nav/aura/basta/persistence/DatabaseScriptsTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(T.newHashSet(orderRepository.findAll()).size(), equalTo(1));
- `src/test/java/no/nav/aura/basta/persistence/OrderRepositoryTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(all, contains(T.hasProperty("id", equalTo(with.getId()))));
- `src/test/java/no/nav/aura/basta/rest/AbstractRestServiceTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(order, notNullValue());
- `src/test/java/no/nav/aura/basta/rest/FasitLookupServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/rest/OrdersRestServiceTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(nodes.size(), equalTo(1));
- `src/test/java/no/nav/aura/basta/rest/api/CertificateRestApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/rest/api/OrderSearchRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/rest/api/ServiceUserRestApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/rest/bigip/BigIPOrderRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/rest/database/OracleOrderRestServiceTest.java`: recipe; TestGuard: removes or changes a check: assertEquals("yields matching endpoint", endpoint, oracleRestService.getOEMEndpointFromFasit("69"));
- `src/test/java/no/nav/aura/basta/rest/mq/MqChannelRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/rest/mq/MqChannelRestValidationServiceTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(e.getReason(), T.containsString(message));
- `src/test/java/no/nav/aura/basta/rest/mq/MqQueueRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/rest/mq/MqQueueRestServiceValidationTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(e.getReason(), T.containsString(message));
- `src/test/java/no/nav/aura/basta/rest/vm/BpmOrderRestServiceTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(order.getExternalId(), is(notNullValue()));
- `src/test/java/no/nav/aura/basta/spring/StandaloneRunnerTestConfig.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/no/nav/aura/basta/util/StringHelperTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(T.generateRandom(14).length(), is(14));

## Decisions for you

- [ ] **TEST no.nav.aura.basta.metrics.PrometheusMetricsTest#initializationError**: model says a person must decide: The `junit-jupiter.version=5.12.1` property pins JUnit 5. Spring Framework 7's `SpringExtension` needs JUnit 6's `junit-jupiter-api`. Fixing this means removing that property or setting it to 6.0.x, and property edits were rejected. Options:
  1. Allow build edits and remove the property.
  2. Allow build edits and set it to 6.0.x.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 286 | 151 |
| Run / failures / errors / skipped | 288 / 0 / 0 / 2 | 153 / 0 / 22 / 2 |

**22 tests fail after the upgrade.**

**Fewer tests ran after the upgrade than before.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 47 | +263 -267 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: UNKNOWN (6 patches) | 5 | +17 -21 |
| Fix loop: JACKSON_3 (2 patches) | 2 | +5 -5 |

### Recipe

- `pom.xml`
- `src/main/java/no/nav/aura/basta/backend/BigIPClient.java`
- `src/main/java/no/nav/aura/basta/backend/FasitRestClient.java`
- `src/main/java/no/nav/aura/basta/backend/FasitUpdateService.java`
- `src/main/java/no/nav/aura/basta/backend/OracleClient.java`
- `src/main/java/no/nav/aura/basta/backend/RestClient.java`
- `src/main/java/no/nav/aura/basta/backend/serviceuser/ActiveDirectory.java`
- `src/main/java/no/nav/aura/basta/backend/serviceuser/cservice/CertificateService.java`
- `src/main/java/no/nav/aura/basta/domain/input/vm/VMOrderInput.java`
- `src/main/java/no/nav/aura/basta/rest/bigip/BigIPOrderRestService.java`
- `src/main/java/no/nav/aura/basta/rest/database/OracleOrderRestService.java`
- `src/main/java/no/nav/aura/basta/rest/serviceuser/ServiceUserCertificateRestService.java`
- `src/main/java/no/nav/aura/basta/rest/serviceuser/ServiceUserCredentialOperationRestService.java`
- `src/main/java/no/nav/aura/basta/rest/vm/AbstractVmOrderRestService.java`
- `src/main/java/no/nav/aura/basta/rest/vm/BpmOrderRestService.java`
- `src/main/java/no/nav/aura/basta/rest/vm/VmOperationsRestService.java`
- `src/main/java/no/nav/aura/basta/rest/vm/WebsphereOrderRestService.java`
- `src/main/java/no/nav/aura/basta/spring/SpringDbConfig.java`
- `src/main/java/no/nav/aura/basta/spring/VaultConfig.java`
- `src/main/java/no/nav/aura/basta/util/ValidationHelper.java`
- `src/test/java/no/nav/aura/basta/ConvertersTest.java`
- `src/test/java/no/nav/aura/basta/StandaloneBastaJettyRunner.java`
- `src/test/java/no/nav/aura/basta/backend/BigIPClientSetupTest.java`
- `src/test/java/no/nav/aura/basta/backend/FasitRestClientTest.java`
- `src/test/java/no/nav/aura/basta/backend/OrderStatusTest.java`
- `src/test/java/no/nav/aura/basta/backend/vmware/orchestrator/OrchestratorUtilTest.java`
- `src/test/java/no/nav/aura/basta/backend/vmware/orchestrator/VmOrderHandlerTest.java`
- `src/test/java/no/nav/aura/basta/domain/MapOperationsTest.java`
- `src/test/java/no/nav/aura/basta/domain/input/mq/MqOrderInputTest.java`
- `src/test/java/no/nav/aura/basta/domain/result/vm/VMOrderResultTest.java`
- `src/test/java/no/nav/aura/basta/persistence/DatabaseScriptsTest.java`
- `src/test/java/no/nav/aura/basta/persistence/OrderRepositoryTest.java`
- `src/test/java/no/nav/aura/basta/rest/AbstractRestServiceTest.java`
- `src/test/java/no/nav/aura/basta/rest/FasitLookupServiceTest.java`
- `src/test/java/no/nav/aura/basta/rest/OrdersRestServiceTest.java`
- `src/test/java/no/nav/aura/basta/rest/api/CertificateRestApiTest.java`
- `src/test/java/no/nav/aura/basta/rest/api/OrderSearchRestServiceTest.java`
- `src/test/java/no/nav/aura/basta/rest/api/ServiceUserRestApiTest.java`
- `src/test/java/no/nav/aura/basta/rest/bigip/BigIPOrderRestServiceTest.java`
- `src/test/java/no/nav/aura/basta/rest/database/OracleOrderRestServiceTest.java`
- `src/test/java/no/nav/aura/basta/rest/mq/MqChannelRestServiceTest.java`
- `src/test/java/no/nav/aura/basta/rest/mq/MqChannelRestValidationServiceTest.java`
- `src/test/java/no/nav/aura/basta/rest/mq/MqQueueRestServiceTest.java`
- `src/test/java/no/nav/aura/basta/rest/mq/MqQueueRestServiceValidationTest.java`
- `src/test/java/no/nav/aura/basta/rest/vm/BpmOrderRestServiceTest.java`
- `src/test/java/no/nav/aura/basta/spring/StandaloneRunnerTestConfig.java`
- `src/test/java/no/nav/aura/basta/util/StringHelperTest.java`

### Kept patches

1. **UNKNOWN** for COMPILE ModelEntityDO.java (model call 2, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/aura/basta/rest/dataobjects/ModelEntityDO.java`
   - Why: The txw2 `@XmlElement` came from a transitive dependency that no longer exists. JAXB and Jackson ignore it at runtime, so removing it keeps behavior unchanged.
2. **UNKNOWN** for COMPILE ResultDO.java (model call 4, attempt 1, US$0.03)
   - Files: `src/main/java/no/nav/aura/basta/rest/dataobjects/ResultDO.java`
   - Why: The txw2 `@XmlElement` was an accidental import that JAXB ignored, and txw2 is no longer on the classpath. Removing it keeps runtime behaviour unchanged.
3. **UNKNOWN** for COMPILE UserDO.java (model call 6, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/aura/basta/rest/dataobjects/UserDO.java`
   - Why: The txw2 `@XmlElement` came in transitively and is no longer on the classpath. JAXB and Jackson ignore it, so removing it keeps behaviour unchanged.
4. **UNKNOWN** for COMPILE SpringDbConfig.java (model call 8, attempt 1, US$0.03)
   - Files: `src/main/java/no/nav/aura/basta/spring/SpringDbConfig.java`
   - Why: Spring Framework 7 removed `orm.hibernate5`. Its Hibernate 7 support, including `HibernateExceptionTranslator`, moved to `org.springframework.orm.jpa.hibernate`.
5. **JACKSON_3** for COMPILE RestClient.java (model call 10, attempt 1, US$0.11)
   - Files: `src/main/java/no/nav/aura/basta/backend/RestClient.java`
   - Why: The recipe dropped the module receiver. Jackson 3 builds in java.time support, so a `SimpleModule` registers the custom `LocalDateTime` deserializer.
6. **UNKNOWN** for COMPILE SpringConfig.java (model call 12, attempt 1, US$0.09)
   - Files: `src/main/java/no/nav/aura/basta/spring/SpringConfig.java`
   - Why: Spring Framework 7 removed `PathMatchConfigurer.setUseTrailingSlashMatch`. `UrlHandlerFilter` strips the trailing slash so callback URLs still match; it runs after security, so access rules are unchanged.
7. **UNKNOWN** for COMPILE SpringDbConfig.java (model call 14, attempt 1, US$0.08)
   - Files: `src/main/java/no/nav/aura/basta/spring/SpringDbConfig.java`
   - Why: Spring 7 removed setUseTrailingSlashMatch. A highest-precedence UrlHandlerFilter strips trailing slashes, so security rules and MVC see the same path.
8. **JACKSON_3** for COMPILE ValidationHelper.java (model call 16, attempt 1, US$0.09)
   - Files: `src/main/java/no/nav/aura/basta/util/ValidationHelper.java`
   - Why: networknt validator 1.5.6 only accepts Jackson 2 JsonNode. Passing the JSON string with InputFormat.JSON avoids mixing Jackson 3 and Jackson 2 types.

## Errors left

22 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 9 | US$0.18 |
| fix | 10 | US$0.62 |
| report | 1 | US$0.05 |
| **Total** | **20** | **US$0.85** |

138012 input and 14809 output tokens.

---

Run `20261203-090911-d118`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
