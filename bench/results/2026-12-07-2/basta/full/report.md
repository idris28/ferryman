# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.12 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

The upgrade from Spring Boot 3.5.12 to 4.2.0 is PARTIAL: the run stopped because the one remaining compile error, in `ValidationHelper.java:57`, is blocked and needs a person to decide. The networknt json-schema-validator library only accepts Jackson 2 types. Most of the work came from the recipe, which changed 47 files. Six follow-up fixes covered three things:

- removing stray txw2 `@XmlElement` imports from `ModelEntityDO`, `ResultDO` and `UserDO`
- adapting `RestClient` to Jackson 3
- adapting `SpringDbConfig` and `SpringConfig` to Spring Framework 7

Because the build still does not compile, the tests were not run after the upgrade. None of these changes has been verified by tests; before the upgrade, 288 tests ran with 0 failures. The first thing to check is the trailing-slash handling. `SpringConfig` no longer calls `setUseTrailingSlashMatch`, and it now relies on a new highest-precedence `UrlHandlerFilter` in `SpringDbConfig` that runs before security, so request matching and access control for paths with a trailing slash depend on that filter.

Worth a second look:
- TestGuard reports that the recipe removed or changed assertions in many test files, including `OrderStatusTest`, `OrderRepositoryTest` and `AbstractRestServiceTest`, so a later green test run would prove less than it did before.
- `RestClient` now registers the custom `LocalDateTime` deserializer through a `SimpleModule` instead of `JavaTimeModule`, and no test has yet confirmed that dates are parsed the same way.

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

- [ ] **COMPILE ValidationHelper.java:57**: JACKSON2_ONLY_LIBRARY needs a person to decide: networknt json-schema-validator only accepts Jackson 2 types, so this call can't move to Jackson 3. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 286 | none |
| Run / failures / errors / skipped | 288 / 0 / 0 / 2 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 47 | +263 -267 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: UNKNOWN (3 patches) | 3 | +0 -9 |
| Fix loop: SPRING_FRAMEWORK_7 (2 patches) | 2 | +12 -15 |
| Fix loop: JACKSON_3 (1 patch) | 1 | +2 -1 |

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
   - Why: The txw2 `@XmlElement` came in transitively and is no longer on the classpath. JAXB and Jackson ignore it, so removing it changes no runtime behaviour.
2. **UNKNOWN** for COMPILE ResultDO.java (model call 4, attempt 1, US$0.03)
   - Files: `src/main/java/no/nav/aura/basta/rest/dataobjects/ResultDO.java`
   - Why: TXW2 `@XmlElement` is a stray import that JAXB and Jackson ignore, and txw2 is no longer on the classpath. Removing it keeps runtime behaviour unchanged.
3. **UNKNOWN** for COMPILE UserDO.java (model call 6, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/aura/basta/rest/dataobjects/UserDO.java`
   - Why: The txw2 `@XmlElement` was an accidental import from a transitive dependency that is no longer present. JAXB and Jackson ignore it, so removing it keeps behaviour unchanged.
4. **SPRING_FRAMEWORK_7** for COMPILE SpringDbConfig.java (model call 8, attempt 1, US$0.07)
   - Files: `src/main/java/no/nav/aura/basta/spring/SpringDbConfig.java`
   - Why: Spring 7 drops orm.hibernate5 and trailing-slash matching. Use the JPA HibernateExceptionTranslator; a highest-precedence UrlHandlerFilter keeps trailing-slash paths working before security.
5. **JACKSON_3** for COMPILE RestClient.java (model call 10, attempt 1, US$0.11)
   - Files: `src/main/java/no/nav/aura/basta/backend/RestClient.java`
   - Why: Jackson 3 removed JavaTimeModule because java.time support is built in. A SimpleModule registers the custom LocalDateTime deserializer on the builder instead.
6. **SPRING_FRAMEWORK_7** for COMPILE SpringConfig.java (model call 12, attempt 1, US$0.08)
   - Files: `src/main/java/no/nav/aura/basta/spring/SpringConfig.java`
   - Why: Spring Framework 7 removed setUseTrailingSlashMatch. The imported SpringDbConfig already registers a highest-precedence UrlHandlerFilter that strips the trailing slash, so this override is redundant.

## Errors left

1 error is still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 7 | US$0.15 |
| fix | 6 | US$0.36 |
| report | 1 | US$0.05 |
| **Total** | **14** | **US$0.55** |

97838 input and 8138 output tokens.

---

Run `20261207-135203-cd28`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
