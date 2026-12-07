## Spring Boot 3.5.13 to 4.2.0

Outcome: **PARTIAL** (cost budget reached (US$2.632036 of US$3.00 spent)). The build is not green yet: see "Needs a decision" below.

PARTIAL: the upgrade from Spring Boot 3.5.13 to 4.2.0 stopped when it reached the cost budget (US$2.63 of US$3.00 spent), with 3 compile errors still open. Only 7 tests ran after the change, against 1,762 before, so the passing results say almost nothing about runtime behaviour. The main change is the recipe's rewrite of 126 files, plus a few compile fixes that were kept. The largest of those fixes is in the root `pom.xml`, which now adds the flyway (test-scoped), security, webmvc and micrometer-metrics starters to every module, because only the root pom was editable. The most important check is whether these module-wide starters are acceptable, since the run data notes they affect all modules. The security starter in particular puts `spring-boot-security` on every module's classpath, and the security-sensitive files changed by the recipe (such as `SecurityAutoConfiguration.java` and `ControllerSecurityConfiguration.java`) went essentially untested.

Worth a second look:
- `HibernateUtils.java` was adapted to Hibernate 7's renamed and re-signatured query internals (`SqmQueryImpl`, `SqlTranslationEngine`, `createJdbcParameterBindings`), and no test run covered it.
- `DefaultTenantConfiguration.java` was patched twice and is still the source of both blocked errors, so it does not compile yet.

### What changed

- OpenRewrite recipe: 126 files, +1189 -976
- UNKNOWN: 2 patches in `hawkbit-ql-jpa/src/main/java/org/eclipse/hawkbit/ql/Node.java`, `hawkbit-ql-jpa/src/main/java/org/eclipse/hawkbit/ql/jpa/utils/HibernateUtils.java`
  - Newer Lombok rejects builderClassName "Builder" with the short `@Builder` name. The fully qualified annotation keeps the `Comparison.Builder` API unchanged.
  - Hibernate 7 renamed QuerySqmImpl to SqmQueryImpl, translators need SqlTranslationEngine, and createJdbcParameterBindings dropped metamodel/tableGroup arguments.
- MODULE_RELOCATION: 4 patches in `pom.xml`, `hawkbit-core/src/main/java/org/eclipse/hawkbit/tenancy/DefaultTenantConfiguration.java`
  - The import is already correct for Boot 4. Its spring-boot-flyway module was missing, so this adds the flyway starter, test-scoped and versionless; side effect: all modules' tests.
  - The import is already correct for Boot 4. The `spring-boot-security` module is missing, so add the security starter. Only the root pom is editable, so every module gets it.
  - Boot 4 moved WebMvcObservationAutoConfiguration into the spring-boot-webmvc module (`org.springframework.boot.webmvc.autoconfigure`), so the starter is added; this patch uses minimal context.
  - ObservationProperties moved to `spring-boot-micrometer-observation` (`org.springframework.boot.micrometer.observation.autoconfigure`), which comes in via spring-boot-starter-micrometer-metrics. AutoConfiguration ordering name updated to match.

### Review closely

- [ ] Security-related: `hawkbit-autoconfigure/src/main/java/org/eclipse/hawkbit/autoconfigure/security/SecurityAutoConfiguration.java`: recipe
- [ ] Security-related: `hawkbit-autoconfigure/src/main/java/org/eclipse/hawkbit/autoconfigure/security/StaticUserManagementAutoConfiguration.java`: recipe
- [ ] Security-related: `hawkbit-core/src/main/java/org/eclipse/hawkbit/auth/StaticAuthenticationProvider.java`: recipe
- [ ] Security-related: `hawkbit-core/src/main/java/org/eclipse/hawkbit/context/AccessContext.java`: recipe
- [ ] Security-related: `hawkbit-ddi/hawkbit-ddi-server/src/test/java/org/eclipse/hawkbit/app/ddi/AbstractSecurityTest.java`: recipe
- [ ] Security-related: `hawkbit-ddi/hawkbit-ddi-starter/src/main/java/org/eclipse/hawkbit/autoconfigure/ddi/ControllerSecurityConfiguration.java`: recipe
- [ ] Security-related: `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/AbstractSecurityTest.java`: recipe
- [ ] Security-related: `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/AbstractSecurityTest.java`: recipe
- [ ] Security-related: `hawkbit-repository/hawkbit-repository-api/src/main/java/org/eclipse/hawkbit/repository/DeploymentManagement.java`: recipe
- [ ] Security-related: `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/JpaRepositoryConfiguration.java`: recipe
- [ ] pom.xml: `hawkbit-core/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-ddi/hawkbit-ddi-resource/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-ddi/hawkbit-ddi-server/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-ddi/hawkbit-ddi-starter/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-dmf/hawkbit-dmf-api/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-mcp/hawkbit-mcp-server/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-mcp/hawkbit-mcp-starter/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-mgmt/hawkbit-mgmt-resource/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-mgmt/hawkbit-mgmt-server/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-mgmt/hawkbit-mgmt-starter/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-monolith/hawkbit-update-server/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-ql-jpa/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-repository/hawkbit-repository-jpa-eclipselink/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-repository/hawkbit-repository-jpa-flyway/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-repository/hawkbit-repository-jpa-hibernate/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-repository/hawkbit-repository-jpa-init/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-repository/hawkbit-repository-jpa/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-repository/hawkbit-repository-test/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-rest/hawkbit-rest-core/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-sdk/hawkbit-sdk-commons/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-sdk/hawkbit-sdk-demo/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-sdk/hawkbit-sdk-device/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-sdk/hawkbit-sdk-dmf/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-sdk/hawkbit-sdk-mgmt/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-sdk/pom.xml`: recipe
- [ ] pom.xml: `hawkbit-ui/pom.xml`: recipe
- [ ] pom.xml: `pom.xml`: recipe, patch (call 7, MODULE_RELOCATION), patch (call 9, MODULE_RELOCATION), patch (call 19, MODULE_RELOCATION), patch (call 24, MODULE_RELOCATION)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiActionFeedbackTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiActionHistoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiArtifactHashTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiArtifactTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiCancelActionToStopTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiCancelTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiChunkTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiConfigDataTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiConfigTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiConfirmationBaseTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiControllerBaseTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiDeploymentBaseTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiDeploymentTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiMetadataTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiPollingTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiProgressTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiResultTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiStatusTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-resource/src/test/java/org/eclipse/hawkbit/ddi/rest/resource/AbstractDDiApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-resource/src/test/java/org/eclipse/hawkbit/ddi/rest/resource/DdiArtifactDownloadTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ddi/hawkbit-ddi-server/src/test/java/org/eclipse/hawkbit/app/ddi/AbstractSecurityTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-dmf/hawkbit-dmf-amqp/src/test/java/org/eclipse/hawkbit/integration/AmqpMessageHandlerServiceIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-mgmt/hawkbit-mgmt-api/src/test/java/org/eclipse/hawkbit/mgmt/json/model/AuditFieldSerializationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-mgmt/hawkbit-mgmt-api/src/test/java/org/eclipse/hawkbit/mgmt/json/model/distributionset/MgmtTargetAssignmentResponseBodyTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/MgmtBasicAuthResourceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/MgmtTargetResourceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/MgmtTenantManagementResourceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/util/ResourceUtility.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/AbstractSecurityTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/CorsTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/PreAuthorizeEnabledTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/AbstractSecurityTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/CorsTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/PreAuthorizeEnabledTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-ql-jpa/src/test/java/org/eclipse/hawkbit/ql/jpa/SpecificationBuilderTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/ql/rsql/VirtualPropertyResolverTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/AbstractJpaIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/event/RepositoryEntityEventTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-rest/hawkbit-rest-core/src/test/java/org/eclipse/hawkbit/rest/AbstractRestIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)

### Needs a decision

- [ ] **COMPILE DefaultTenantConfiguration.java:24**: no kept fix after 4 attempts
- [ ] **COMPILE DefaultTenantConfiguration.java:26**: model says a person must decide: The classes now live in `org.springframework.boot.data.metrics`, in the `spring-boot-data-commons` module. No starter brings in only that module. Options: (a) Add `org.springframework.boot:spring-boot-data-commons` to `hawkbit-core/pom.xml`. That file is not editable here. (b) Add `spring-boot-starter-data-jpa` to the root pom. This forces JPA onto every module. (c) Drop the repository-tags customisation.

### Tests

Executed (run minus skipped): 1762 before, 7 after; 0 failure(s), 0 error(s) after.

---

Generated by Ferryman (run `20261207-123059-06c9`, 26 model call(s), US$2.71). The full report is `report.md` in the run folder.
