# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.12 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

**PARTIAL** upgrade from Spring Boot 3.5.12 to 4.2.0, stopped because every remaining error is blocked or reported. One compile error is left, in `ValidationHelper.java:57`, because networknt json-schema-validator only accepts Jackson 2 types. As a result, no tests ran after the upgrade (286 executed before), so none of the changes below are verified by tests.

The recipe changed 47 files. Seven model fixes, costing US$0.58 in total, covered the rest:

* Removed stray txw2 `@XmlElement` imports from `ModelEntityDO.java`, `ResultDO.java` and `UserDO.java`.
* Moved `HibernateExceptionTranslator` to `org.springframework.orm.jpa.hibernate`.
* Re-registered the custom `LocalDateTime` deserializer in `RestClient.java` through a `SimpleModule`.
* Replaced the removed `setUseTrailingSlashMatch` with a `UrlHandlerFilter`.

The most important check is the trailing-slash replacement. A `UrlHandlerFilter` at highest precedence now runs in front of the security filters. The second fix to `SpringDbConfig.java` gives the same trailing-slash reason as the fix to `SpringConfig.java`. Check whether a database config class really needed this filter or whether it is now registered twice, because no test ran to confirm that security rules still see the same paths.

Worth a second look:
- TestGuard reports that the recipe removed or changed assertions in 16 test files, including `AbstractRestServiceTest.java`, which is also marked as security-relevant.
- The `RestClient.java` fix rewired how the custom deserializer is registered after the recipe dropped the module receiver, and no test has exercised it yet.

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
| Fix loop: SPRING_FRAMEWORK_7 (3 patches) | 2 | +22 -13 |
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
   - Why: The txw2 `@XmlElement` was an accidental internal import that JAXB and Jackson ignore. Its transitive jar is gone, so removing it keeps behavior unchanged.
2. **UNKNOWN** for COMPILE ResultDO.java (model call 4, attempt 1, US$0.03)
   - Files: `src/main/java/no/nav/aura/basta/rest/dataobjects/ResultDO.java`
   - Why: The txw2 `@XmlElement` came from a transitive dependency that is now gone. JAXB and Jackson ignore it, so removing it keeps runtime behaviour unchanged.
3. **UNKNOWN** for COMPILE UserDO.java (model call 6, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/aura/basta/rest/dataobjects/UserDO.java`
   - Why: The txw2 `@XmlElement` was an accidental transitive import that JAXB and Jackson ignore. Removing it fixes compilation and keeps runtime behavior the same.
4. **SPRING_FRAMEWORK_7** for COMPILE SpringDbConfig.java (model call 8, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/aura/basta/spring/SpringDbConfig.java`
   - Why: Spring Framework 7 removed `orm.hibernate5`. `HibernateExceptionTranslator` now lives in `org.springframework.orm.jpa.hibernate` with the same behaviour.
5. **JACKSON_3** for COMPILE RestClient.java (model call 10, attempt 1, US$0.11)
   - Files: `src/main/java/no/nav/aura/basta/backend/RestClient.java`
   - Why: The recipe dropped the module receiver (JavaTimeModule is built into Jackson 3). Registering the custom LocalDateTime deserializer through a SimpleModule restores it.
6. **SPRING_FRAMEWORK_7** for COMPILE SpringConfig.java (model call 12, attempt 1, US$0.10)
   - Files: `src/main/java/no/nav/aura/basta/spring/SpringConfig.java`
   - Why: Spring Framework 7 removed setUseTrailingSlashMatch. A UrlHandlerFilter registered at highest precedence keeps trailing-slash callbacks working, and the security filters see the same path.
7. **SPRING_FRAMEWORK_7** for COMPILE SpringDbConfig.java (model call 14, attempt 1, US$0.06)
   - Files: `src/main/java/no/nav/aura/basta/spring/SpringDbConfig.java`
   - Why: Framework 7 removed setUseTrailingSlashMatch. A UrlHandlerFilter registered at highest precedence keeps trailing-slash URLs reaching the same handlers and security rules.

## Errors left

1 error is still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 8 | US$0.17 |
| fix | 7 | US$0.41 |
| report | 1 | US$0.05 |
| **Total** | **16** | **US$0.63** |

108977 input and 9709 output tokens.

---

Run `20261207-120741-9002`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
