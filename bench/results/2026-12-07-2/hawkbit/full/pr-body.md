## Spring Boot 3.5.13 to 4.2.0

Outcome: **PARTIAL** (cost budget reached (US$2.734704 of US$3.00 spent)). The build is not green yet: see "Needs a decision" below.

The run is **PARTIAL**: it upgraded Spring Boot from 3.5.13 to 4.2.0 on branch `ferryman/boot4` and stopped when it reached the cost budget (US$2.73 of US$3.00 spent), with 6 compile errors still open. Most of the change came from the recipe, which edited 126 files (+1189/−976), and four model fixes were kept on top of it in `Node.java`, `HibernateUtils.java`, `SpecificationBuilderTest.java` and the root `pom.xml`. The most important thing to check is the root `pom.xml` patch from call 9. It adds the spring-boot-security starter to every module only so that `StaticAuthenticationProvider.java` can find `SecurityProperties`, which widens the security dependency well beyond the one module that needs it. That matters because only 7 tests ran after the upgrade, compared with 1830 before, so none of the recipe's changes to security configuration have been exercised. `DefaultTenantConfiguration.java` still does not compile, and the build cannot go green until someone resolves it.

Worth a second look:
- `HibernateUtils.java` now depends on Hibernate 7 internals (`SqmQueryImpl`, `getSqlTranslationEngine()`), which took two attempts to compile and has not been run under any test.
- `SpecificationBuilderTest.java` now excludes Flyway by class name instead of adding the dependency, so confirm that the exclusion still matches the class Boot 4 actually loads.

### What changed

- OpenRewrite recipe: 126 files, +1189 -976
- UNKNOWN: 2 patches in `hawkbit-ql-jpa/src/main/java/org/eclipse/hawkbit/ql/Node.java`, `hawkbit-ql-jpa/src/main/java/org/eclipse/hawkbit/ql/jpa/utils/HibernateUtils.java`
  - Newer Lombok rejects a nested class named "Builder" with a simple-name `@Builder`. Using the full name keeps `Comparison.Builder` unchanged for callers.
  - Hibernate 7 renamed QuerySqmImpl to SqmQueryImpl. Translators now take an SqlAstCreationContext, obtained via getSqlTranslationEngine(). createJdbcParameterBindings dropped the metamodel and table-group arguments.
- MODULE_RELOCATION: 2 patches in `hawkbit-ql-jpa/src/test/java/org/eclipse/hawkbit/ql/jpa/SpecificationBuilderTest.java`, `pom.xml`
  - Module lacks spring-boot-flyway. Excluding Flyway by name keeps the test's intent without adding a Flyway starter to every module via the root pom.
  - The import is already correct for Boot 4, but `SecurityProperties` now ships in spring-boot-security. Only the root pom is editable, so this adds the starter to every module.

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
- [ ] pom.xml: `pom.xml`: recipe, patch (call 9, MODULE_RELOCATION)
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
- [ ] Test file: `hawkbit-ql-jpa/src/test/java/org/eclipse/hawkbit/ql/jpa/SpecificationBuilderTest.java`: recipe; assertions unchanged (checked by TestGuard), patch (call 7, MODULE_RELOCATION)
- [ ] Test file: `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/ql/rsql/VirtualPropertyResolverTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/AbstractJpaIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/event/RepositoryEntityEventTest.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `hawkbit-rest/hawkbit-rest-core/src/test/java/org/eclipse/hawkbit/rest/AbstractRestIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)

### Needs a decision

- [ ] **COMPILE DefaultTenantConfiguration.java:24**: no kept fix after 4 attempts
- [ ] **COMPILE DefaultTenantConfiguration.java:25**: no kept fix after 4 attempts
- [ ] **COMPILE DefaultTenantConfiguration.java:26**: model says a person must decide: The classes moved to `org.springframework.boot.data.metrics` in the `spring-boot-data-commons` module. No starter provides only that module, and only the root pom.xml is editable. Options:
  1. Add `spring-boot-data-commons` (optional) to `hawkbit-core/pom.xml`.
  2. Add `spring-boot-starter-data-jpa` or `spring-boot-starter-data-jdbc` to the root pom. This puts JPA/JDBC in every module and conflicts with EclipseLink.

### Tests

Executed (run minus skipped): 1762 before, 7 after; 0 failure(s), 0 error(s) after.

---

Generated by Ferryman (run `20261207-141537-6260`, 26 model call(s), US$2.82). The full report is `report.md` in the run folder.
