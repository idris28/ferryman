## Spring Boot 3.5.12 to 4.2.0

Outcome: **BLOCKED** (recipe-only: the errors left need the fix loop). The build is not green yet: see "Needs a decision" below.

### What changed

- OpenRewrite recipe: 47 files, +263 -267

### Review closely

- [ ] Security-related: `src/test/java/no/nav/aura/basta/rest/AbstractRestServiceTest.java`: recipe
- [ ] Security-related: `src/test/java/no/nav/aura/basta/rest/bigip/BigIPOrderRestServiceTest.java`: recipe
- [ ] pom.xml: `pom.xml`: recipe
- [ ] Test file: `src/test/java/no/nav/aura/basta/ConvertersTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(T.fasitPlatformTypeEnumFrom(T.T), equalTo(T.T));
- [ ] Test file: `src/test/java/no/nav/aura/basta/StandaloneBastaJettyRunner.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/backend/BigIPClientSetupTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/backend/FasitRestClientTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/backend/OrderStatusTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(T.abbreviateExceptionMessage(e).length(), is(160));
- [ ] Test file: `src/test/java/no/nav/aura/basta/backend/vmware/orchestrator/OrchestratorUtilTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(hostnames, T.containsInAnyOrder("host1", "host2", "host3"));
- [ ] Test file: `src/test/java/no/nav/aura/basta/backend/vmware/orchestrator/VmOrderHandlerTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(failedOrder.getStatus(), is(T.T));
- [ ] Test file: `src/test/java/no/nav/aura/basta/domain/MapOperationsTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(map.get("balle"), is(nullValue()));
- [ ] Test file: `src/test/java/no/nav/aura/basta/domain/input/mq/MqOrderInputTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat("norske bokstaver", input.generateDescription(new T("a123123123", "Bæ bø", new T<>(), false)), not(containsString("bø")));
- [ ] Test file: `src/test/java/no/nav/aura/basta/domain/result/vm/VMOrderResultTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(results.size(), is(3));
- [ ] Test file: `src/test/java/no/nav/aura/basta/persistence/DatabaseScriptsTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(T.newHashSet(orderRepository.findAll()).size(), equalTo(1));
- [ ] Test file: `src/test/java/no/nav/aura/basta/persistence/OrderRepositoryTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(all, contains(T.hasProperty("id", equalTo(with.getId()))));
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/AbstractRestServiceTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(order, notNullValue());
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/FasitLookupServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/OrdersRestServiceTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(nodes.size(), equalTo(1));
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/api/CertificateRestApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/api/OrderSearchRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/api/ServiceUserRestApiTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/bigip/BigIPOrderRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/database/OracleOrderRestServiceTest.java`: recipe; TestGuard: removes or changes a check: assertEquals("yields matching endpoint", endpoint, oracleRestService.getOEMEndpointFromFasit("69"));
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/mq/MqChannelRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/mq/MqChannelRestValidationServiceTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(e.getReason(), T.containsString(message));
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/mq/MqQueueRestServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/mq/MqQueueRestServiceValidationTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(e.getReason(), T.containsString(message));
- [ ] Test file: `src/test/java/no/nav/aura/basta/rest/vm/BpmOrderRestServiceTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(order.getExternalId(), is(notNullValue()));
- [ ] Test file: `src/test/java/no/nav/aura/basta/spring/StandaloneRunnerTestConfig.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/no/nav/aura/basta/util/StringHelperTest.java`: recipe; TestGuard: removes or changes a check: T.assertThat(T.generateRandom(14).length(), is(14));

### Tests

Executed (run minus skipped): 286 before, none after.

---

Generated by Ferryman (run `20261202-213659-8bae`, 0 model call(s), US$0.00). The full report is `report.md` in the run folder.
