## Spring Boot 3.5.12 to 4.2.0

Outcome: **PARTIAL** (every remaining error is blocked or reported). The build is not green yet: see "Needs a decision" below.

**PARTIAL:** the upgrade from Spring Boot 3.5.12 to 4.2.0 on branch `ferryman/boot4` stopped because every remaining error is blocked or reported, and 22 test errors remain. The bulk of the change is the recipe's edit of 47 files, plus eight model fixes for compile errors, covering:
- txw2 `@XmlElement` imports removed from `ModelEntityDO.java`, `ResultDO.java` and `UserDO.java`
- the move of `HibernateExceptionTranslator` to `org.springframework.orm.jpa.hibernate`
- Jackson 3 adjustments in `RestClient.java` and `ValidationHelper.java`
- a `UrlHandlerFilter` that replaces the removed `setUseTrailingSlashMatch`

The most important thing to check is how much of the suite actually ran. Only 151 of the 286 previously executed tests ran, likely because the `junit-jupiter.version=5.12.1` pin is blocked pending a decision, so most of this branch's behaviour is unverified by tests.

Worth a second look:
- Two separate fixes added trailing-slash handling, one in `SpringConfig.java` and one in `SpringDbConfig.java`, and their explanations disagree. One says the `UrlHandlerFilter` runs after security and the other says it runs at highest precedence, so check whether there are now two filters and where each sits relative to security.
- TestGuard reports that the recipe removed or changed assertions in many test files, including `OrderStatusTest.java`, `OrderRepositoryTest.java` and `AbstractRestServiceTest.java`, so a passing run would not prove those checks still hold.

### What changed

- OpenRewrite recipe: 47 files, +263 -267
- UNKNOWN: 6 patches in `src/main/java/no/nav/aura/basta/rest/dataobjects/ModelEntityDO.java`, `src/main/java/no/nav/aura/basta/rest/dataobjects/ResultDO.java`, `src/main/java/no/nav/aura/basta/rest/dataobjects/UserDO.java`, `src/main/java/no/nav/aura/basta/spring/SpringDbConfig.java`, `src/main/java/no/nav/aura/basta/spring/SpringConfig.java`
  - The txw2 `@XmlElement` came from a transitive dependency that no longer exists. JAXB and Jackson ignore it at runtime, so removing it keeps behavior unchanged.
  - The txw2 `@XmlElement` was an accidental import that JAXB ignored, and txw2 is no longer on the classpath. Removing it keeps runtime behaviour unchanged.
  - The txw2 `@XmlElement` came in transitively and is no longer on the classpath. JAXB and Jackson ignore it, so removing it keeps behaviour unchanged.
  - Spring Framework 7 removed `orm.hibernate5`. Its Hibernate 7 support, including `HibernateExceptionTranslator`, moved to `org.springframework.orm.jpa.hibernate`.
  - Spring Framework 7 removed `PathMatchConfigurer.setUseTrailingSlashMatch`. `UrlHandlerFilter` strips the trailing slash so callback URLs still match; it runs after security, so access rules are unchanged.
  - Spring 7 removed setUseTrailingSlashMatch. A highest-precedence UrlHandlerFilter strips trailing slashes, so security rules and MVC see the same path.
- JACKSON_3: 2 patches in `src/main/java/no/nav/aura/basta/backend/RestClient.java`, `src/main/java/no/nav/aura/basta/util/ValidationHelper.java`
  - The recipe dropped the module receiver. Jackson 3 builds in java.time support, so a `SimpleModule` registers the custom `LocalDateTime` deserializer.
  - networknt validator 1.5.6 only accepts Jackson 2 JsonNode. Passing the JSON string with InputFormat.JSON avoids mixing Jackson 3 and Jackson 2 types.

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

- [ ] **TEST no.nav.aura.basta.metrics.PrometheusMetricsTest#initializationError**: model says a person must decide: The `junit-jupiter.version=5.12.1` property pins JUnit 5. Spring Framework 7's `SpringExtension` needs JUnit 6's `junit-jupiter-api`. Fixing this means removing that property or setting it to 6.0.x, and property edits were rejected. Options:
  1. Allow build edits and remove the property.
  2. Allow build edits and set it to 6.0.x.

### Tests

Executed (run minus skipped): 286 before, 151 after; 0 failure(s), 22 error(s) after.

---

Generated by Ferryman (run `20261203-090911-d118`, 20 model call(s), US$0.85). The full report is `report.md` in the run folder.
