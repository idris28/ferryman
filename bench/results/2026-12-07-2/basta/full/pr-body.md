## Spring Boot 3.5.12 to 4.2.0

Outcome: **PARTIAL** (every remaining error is blocked or reported). The build is not green yet: see "Needs a decision" below.

The upgrade from Spring Boot 3.5.12 to 4.2.0 is PARTIAL: the run stopped because the one remaining compile error, in `ValidationHelper.java:57`, is blocked and needs a person to decide. The networknt json-schema-validator library only accepts Jackson 2 types. Most of the work came from the recipe, which changed 47 files. Six follow-up fixes covered three things:

- removing stray txw2 `@XmlElement` imports from `ModelEntityDO`, `ResultDO` and `UserDO`
- adapting `RestClient` to Jackson 3
- adapting `SpringDbConfig` and `SpringConfig` to Spring Framework 7

Because the build still does not compile, the tests were not run after the upgrade. None of these changes has been verified by tests; before the upgrade, 288 tests ran with 0 failures. The first thing to check is the trailing-slash handling. `SpringConfig` no longer calls `setUseTrailingSlashMatch`, and it now relies on a new highest-precedence `UrlHandlerFilter` in `SpringDbConfig` that runs before security, so request matching and access control for paths with a trailing slash depend on that filter.

Worth a second look:
- TestGuard reports that the recipe removed or changed assertions in many test files, including `OrderStatusTest`, `OrderRepositoryTest` and `AbstractRestServiceTest`, so a later green test run would prove less than it did before.
- `RestClient` now registers the custom `LocalDateTime` deserializer through a `SimpleModule` instead of `JavaTimeModule`, and no test has yet confirmed that dates are parsed the same way.

### What changed

- OpenRewrite recipe: 47 files, +263 -267
- UNKNOWN: 3 patches in `src/main/java/no/nav/aura/basta/rest/dataobjects/ModelEntityDO.java`, `src/main/java/no/nav/aura/basta/rest/dataobjects/ResultDO.java`, `src/main/java/no/nav/aura/basta/rest/dataobjects/UserDO.java`
  - The txw2 `@XmlElement` came in transitively and is no longer on the classpath. JAXB and Jackson ignore it, so removing it changes no runtime behaviour.
  - TXW2 `@XmlElement` is a stray import that JAXB and Jackson ignore, and txw2 is no longer on the classpath. Removing it keeps runtime behaviour unchanged.
  - The txw2 `@XmlElement` was an accidental import from a transitive dependency that is no longer present. JAXB and Jackson ignore it, so removing it keeps behaviour unchanged.
- SPRING_FRAMEWORK_7: 2 patches in `src/main/java/no/nav/aura/basta/spring/SpringDbConfig.java`, `src/main/java/no/nav/aura/basta/spring/SpringConfig.java`
  - Spring 7 drops orm.hibernate5 and trailing-slash matching. Use the JPA HibernateExceptionTranslator; a highest-precedence UrlHandlerFilter keeps trailing-slash paths working before security.
  - Spring Framework 7 removed setUseTrailingSlashMatch. The imported SpringDbConfig already registers a highest-precedence UrlHandlerFilter that strips the trailing slash, so this override is redundant.
- JACKSON_3: 1 patch in `src/main/java/no/nav/aura/basta/backend/RestClient.java`
  - Jackson 3 removed JavaTimeModule because java.time support is built in. A SimpleModule registers the custom LocalDateTime deserializer on the builder instead.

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

Generated by Ferryman (run `20261207-135203-cd28`, 14 model call(s), US$0.55). The full report is `report.md` in the run folder.
