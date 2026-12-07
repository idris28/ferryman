## Spring Boot 3.5.12 to 4.2.0

Outcome: **PARTIAL** (every remaining error is blocked or reported). The build is not green yet: see "Needs a decision" below.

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

### What changed

- OpenRewrite recipe: 47 files, +263 -267
- UNKNOWN: 3 patches in `src/main/java/no/nav/aura/basta/rest/dataobjects/ModelEntityDO.java`, `src/main/java/no/nav/aura/basta/rest/dataobjects/ResultDO.java`, `src/main/java/no/nav/aura/basta/rest/dataobjects/UserDO.java`
  - The txw2 `@XmlElement` was an accidental internal import that JAXB and Jackson ignore. Its transitive jar is gone, so removing it keeps behavior unchanged.
  - The txw2 `@XmlElement` came from a transitive dependency that is now gone. JAXB and Jackson ignore it, so removing it keeps runtime behaviour unchanged.
  - The txw2 `@XmlElement` was an accidental transitive import that JAXB and Jackson ignore. Removing it fixes compilation and keeps runtime behavior the same.
- SPRING_FRAMEWORK_7: 3 patches in `src/main/java/no/nav/aura/basta/spring/SpringDbConfig.java`, `src/main/java/no/nav/aura/basta/spring/SpringConfig.java`
  - Spring Framework 7 removed `orm.hibernate5`. `HibernateExceptionTranslator` now lives in `org.springframework.orm.jpa.hibernate` with the same behaviour.
  - Spring Framework 7 removed setUseTrailingSlashMatch. A UrlHandlerFilter registered at highest precedence keeps trailing-slash callbacks working, and the security filters see the same path.
  - Framework 7 removed setUseTrailingSlashMatch. A UrlHandlerFilter registered at highest precedence keeps trailing-slash URLs reaching the same handlers and security rules.
- JACKSON_3: 1 patch in `src/main/java/no/nav/aura/basta/backend/RestClient.java`
  - The recipe dropped the module receiver (JavaTimeModule is built into Jackson 3). Registering the custom LocalDateTime deserializer through a SimpleModule restores it.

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

### Needs a decision

- [ ] **COMPILE ValidationHelper.java:57**: JACKSON2_ONLY_LIBRARY needs a person to decide: networknt json-schema-validator only accepts Jackson 2 types, so this call can't move to Jackson 3. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library

### Tests

Executed (run minus skipped): 286 before, none after.

---

Generated by Ferryman (run `20261207-120741-9002`, 16 model call(s), US$0.63). The full report is `report.md` in the run folder.
