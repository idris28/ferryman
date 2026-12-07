# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.12 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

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

None.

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

## Errors left

13 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-120700-f6bd`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
