## Spring Boot 3.5.13 to 4.2.0

Outcome: **PARTIAL** (cost budget reached (US$2.613096 of US$3.00 spent)). The build is not green yet: see "Needs a decision" below.

This upgrade from Spring Boot 3.5.13 to 4.2.0 is PARTIAL: the run stopped when it hit the cost budget (US$2.61 of US$3.00 spent), with 5 compile errors still left. Most of the change comes from the recipe, which touched 126 files. On top of that, five model fixes were kept: a Lombok `@lombok.Builder` fix in `Node.java`, Hibernate 7 API updates in `HibernateUtils.java`, and Boot 4 module relocations (Flyway, Security, WebMvc) that add dependencies to the root `pom.xml`. The most important check is that the branch does not build yet. `DefaultTenantConfiguration.java` is still blocked at lines 24, 26 and 92, so only 7 tests ran after the upgrade, against 1830 before. The 7 passing tests tell you almost nothing about whether behaviour is preserved, including in the recipe-changed security classes.

Worth a second look:
- The root `pom.xml` now carries starters added for module relocation (`spring-boot-starter-flyway` in test scope, the security starter and the webmvc starter), which may pull them into every module.
- The `HibernateUtils.java` rewrite changes how SQL translation and JDBC parameter bindings are built. It took two attempts and is not covered by any test that ran.

### What changed

- OpenRewrite recipe: 126 files, +1189 -976
- UNKNOWN: 2 patches in `hawkbit-ql-jpa/src/main/java/org/eclipse/hawkbit/ql/Node.java`, `hawkbit-ql-jpa/src/main/java/org/eclipse/hawkbit/ql/jpa/utils/HibernateUtils.java`
  - Newer Lombok rejects the imported `@Builder` when the generated builder is named "Builder". Using fully-qualified `@lombok.Builder` keeps the `Comparison.Builder` API unchanged.
  - Hibernate 7 renamed QuerySqmImpl to SqmQueryImpl. Translators now need a SqlAstCreationContext (the session factory's SqlTranslationEngine). createJdbcParameterBindings no longer takes the metamodel or tableGroup arguments.
- MODULE_RELOCATION: 3 patches in `pom.xml`, `hawkbit-core/src/main/java/org/eclipse/hawkbit/tenancy/DefaultTenantConfiguration.java`
  - The import is already correct for Boot 4. `FlywayAutoConfiguration` now lives in the spring-boot-flyway module, so this adds `spring-boot-starter-flyway` with test scope.
  - The import is already correct for Boot 4. `SecurityProperties` now lives in the `spring-boot-security` module, which `spring-boot-starter-security` brings in.
  - Boot 4 moved WebMvcObservationAutoConfiguration into the spring-boot-webmvc module. The new package is `org.springframework.boot.webmvc.autoconfigure`, so the import changes and the webmvc starter is added.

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
- [ ] pom.xml: `pom.xml`: recipe, patch (call 7, MODULE_RELOCATION), patch (call 9, MODULE_RELOCATION), patch (call 18, MODULE_RELOCATION)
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
- [ ] **COMPILE DefaultTenantConfiguration.java:26**: model says a person must decide: The classes moved to `org.springframework.boot.data.metrics` in the `spring-boot-data-commons` module. I don't know of a starter for that module alone, and only the root pom is editable. A person must choose:
  1. add `spring-boot-data-commons` to `hawkbit-core/pom.xml` (preferred);
  2. add `spring-boot-starter-data-jpa` to the root pom, which pulls Hibernate into every module;
  3. drop the tenant repository-tags bean.
- [ ] **COMPILE DefaultTenantConfiguration.java:92**: no kept fix after 4 attempts

### Tests

Executed (run minus skipped): 1762 before, 7 after; 0 failure(s), 0 error(s) after.

---

Generated by Ferryman (run `20261203-094410-92be`, 27 model call(s), US$2.69). The full report is `report.md` in the run folder.
