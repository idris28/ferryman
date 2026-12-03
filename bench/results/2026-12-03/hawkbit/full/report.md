# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.13 to 4.2.0 on branch `ferryman/boot4` (cost budget reached (US$2.613096 of US$3.00 spent)).

## Summary

This upgrade from Spring Boot 3.5.13 to 4.2.0 is PARTIAL: the run stopped when it hit the cost budget (US$2.61 of US$3.00 spent), with 5 compile errors still left. Most of the change comes from the recipe, which touched 126 files. On top of that, five model fixes were kept: a Lombok `@lombok.Builder` fix in `Node.java`, Hibernate 7 API updates in `HibernateUtils.java`, and Boot 4 module relocations (Flyway, Security, WebMvc) that add dependencies to the root `pom.xml`. The most important check is that the branch does not build yet. `DefaultTenantConfiguration.java` is still blocked at lines 24, 26 and 92, so only 7 tests ran after the upgrade, against 1830 before. The 7 passing tests tell you almost nothing about whether behaviour is preserved, including in the recipe-changed security classes.

Worth a second look:
- The root `pom.xml` now carries starters added for module relocation (`spring-boot-starter-flyway` in test scope, the security starter and the webmvc starter), which may pull them into every module.
- The `HibernateUtils.java` rewrite changes how SQL translation and JDBC parameter bindings are built. It took two attempts and is not covered by any test that ran.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `hawkbit-autoconfigure/src/main/java/org/eclipse/hawkbit/autoconfigure/security/SecurityAutoConfiguration.java`: recipe
- `hawkbit-autoconfigure/src/main/java/org/eclipse/hawkbit/autoconfigure/security/StaticUserManagementAutoConfiguration.java`: recipe
- `hawkbit-core/src/main/java/org/eclipse/hawkbit/auth/StaticAuthenticationProvider.java`: recipe
- `hawkbit-core/src/main/java/org/eclipse/hawkbit/context/AccessContext.java`: recipe
- `hawkbit-ddi/hawkbit-ddi-server/src/test/java/org/eclipse/hawkbit/app/ddi/AbstractSecurityTest.java`: recipe
- `hawkbit-ddi/hawkbit-ddi-starter/src/main/java/org/eclipse/hawkbit/autoconfigure/ddi/ControllerSecurityConfiguration.java`: recipe
- `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/AbstractSecurityTest.java`: recipe
- `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/AbstractSecurityTest.java`: recipe
- `hawkbit-repository/hawkbit-repository-api/src/main/java/org/eclipse/hawkbit/repository/DeploymentManagement.java`: recipe
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/JpaRepositoryConfiguration.java`: recipe

### pom.xml

Dependency and build changes.

- `hawkbit-core/pom.xml`: recipe
- `hawkbit-ddi/hawkbit-ddi-resource/pom.xml`: recipe
- `hawkbit-ddi/hawkbit-ddi-server/pom.xml`: recipe
- `hawkbit-ddi/hawkbit-ddi-starter/pom.xml`: recipe
- `hawkbit-dmf/hawkbit-dmf-api/pom.xml`: recipe
- `hawkbit-mcp/hawkbit-mcp-server/pom.xml`: recipe
- `hawkbit-mcp/hawkbit-mcp-starter/pom.xml`: recipe
- `hawkbit-mgmt/hawkbit-mgmt-resource/pom.xml`: recipe
- `hawkbit-mgmt/hawkbit-mgmt-server/pom.xml`: recipe
- `hawkbit-mgmt/hawkbit-mgmt-starter/pom.xml`: recipe
- `hawkbit-monolith/hawkbit-update-server/pom.xml`: recipe
- `hawkbit-ql-jpa/pom.xml`: recipe
- `hawkbit-repository/hawkbit-repository-jpa-eclipselink/pom.xml`: recipe
- `hawkbit-repository/hawkbit-repository-jpa-flyway/pom.xml`: recipe
- `hawkbit-repository/hawkbit-repository-jpa-hibernate/pom.xml`: recipe
- `hawkbit-repository/hawkbit-repository-jpa-init/pom.xml`: recipe
- `hawkbit-repository/hawkbit-repository-jpa/pom.xml`: recipe
- `hawkbit-repository/hawkbit-repository-test/pom.xml`: recipe
- `hawkbit-rest/hawkbit-rest-core/pom.xml`: recipe
- `hawkbit-sdk/hawkbit-sdk-commons/pom.xml`: recipe
- `hawkbit-sdk/hawkbit-sdk-demo/pom.xml`: recipe
- `hawkbit-sdk/hawkbit-sdk-device/pom.xml`: recipe
- `hawkbit-sdk/hawkbit-sdk-dmf/pom.xml`: recipe
- `hawkbit-sdk/hawkbit-sdk-mgmt/pom.xml`: recipe
- `hawkbit-sdk/pom.xml`: recipe
- `hawkbit-ui/pom.xml`: recipe
- `pom.xml`: recipe, patch (call 7, MODULE_RELOCATION), patch (call 9, MODULE_RELOCATION), patch (call 18, MODULE_RELOCATION)

### Test file

Check that every test still checks what it did before.

- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiActionFeedbackTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiActionHistoryTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiArtifactHashTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiArtifactTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiCancelActionToStopTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiCancelTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiChunkTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiConfigDataTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiConfigTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiConfirmationBaseTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiControllerBaseTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiDeploymentBaseTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiDeploymentTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiMetadataTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiPollingTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiProgressTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiResultTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiStatusTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-resource/src/test/java/org/eclipse/hawkbit/ddi/rest/resource/AbstractDDiApiIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-resource/src/test/java/org/eclipse/hawkbit/ddi/rest/resource/DdiArtifactDownloadTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ddi/hawkbit-ddi-server/src/test/java/org/eclipse/hawkbit/app/ddi/AbstractSecurityTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-dmf/hawkbit-dmf-amqp/src/test/java/org/eclipse/hawkbit/integration/AmqpMessageHandlerServiceIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-mgmt/hawkbit-mgmt-api/src/test/java/org/eclipse/hawkbit/mgmt/json/model/AuditFieldSerializationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-mgmt/hawkbit-mgmt-api/src/test/java/org/eclipse/hawkbit/mgmt/json/model/distributionset/MgmtTargetAssignmentResponseBodyTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/MgmtBasicAuthResourceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/MgmtTargetResourceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/MgmtTenantManagementResourceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/util/ResourceUtility.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/AbstractSecurityTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/CorsTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/PreAuthorizeEnabledTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/AbstractSecurityTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/CorsTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/PreAuthorizeEnabledTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-ql-jpa/src/test/java/org/eclipse/hawkbit/ql/jpa/SpecificationBuilderTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/ql/rsql/VirtualPropertyResolverTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/AbstractJpaIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/event/RepositoryEntityEventTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-rest/hawkbit-rest-core/src/test/java/org/eclipse/hawkbit/rest/AbstractRestIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

- [ ] **COMPILE DefaultTenantConfiguration.java:24**: no kept fix after 4 attempts
- [ ] **COMPILE DefaultTenantConfiguration.java:26**: model says a person must decide: The classes moved to `org.springframework.boot.data.metrics` in the `spring-boot-data-commons` module. I don't know of a starter for that module alone, and only the root pom is editable. A person must choose:
  1. add `spring-boot-data-commons` to `hawkbit-core/pom.xml` (preferred);
  2. add `spring-boot-starter-data-jpa` to the root pom, which pulls Hibernate into every module;
  3. drop the tenant repository-tags bean.
- [ ] **COMPILE DefaultTenantConfiguration.java:92**: no kept fix after 4 attempts

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 1762 | 7 |
| Run / failures / errors / skipped | 1830 / 0 / 0 / 68 | 7 / 0 / 0 / 0 |

**Fewer tests ran after the upgrade than before.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 126 | +1189 -976 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: UNKNOWN (2 patches) | 2 | +6 -8 |
| Fix loop: MODULE_RELOCATION (3 patches) | 2 | +15 -1 |

### Recipe

- `hawkbit-artifact/hawkbit-artifact-fs/src/main/java/org/eclipse/hawkbit/artifact/fs/FileArtifactStorage.java`
- `hawkbit-autoconfigure/src/main/java/org/eclipse/hawkbit/autoconfigure/security/SecurityAutoConfiguration.java`
- `hawkbit-autoconfigure/src/main/java/org/eclipse/hawkbit/autoconfigure/security/StaticUserManagementAutoConfiguration.java`
- `hawkbit-core/pom.xml`
- `hawkbit-core/src/main/java/org/eclipse/hawkbit/auth/StaticAuthenticationProvider.java`
- `hawkbit-core/src/main/java/org/eclipse/hawkbit/context/AccessContext.java`
- `hawkbit-core/src/main/java/org/eclipse/hawkbit/tenancy/DefaultTenantConfiguration.java`
- `hawkbit-core/src/main/java/org/eclipse/hawkbit/tenancy/TenantAwareCacheManager.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/main/java/org/eclipse/hawkbit/ddi/json/model/DdiActivateAutoConfirmation.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/main/java/org/eclipse/hawkbit/ddi/json/model/DdiConfirmationFeedback.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/main/java/org/eclipse/hawkbit/ddi/json/model/DdiDeployment.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/main/java/org/eclipse/hawkbit/ddi/json/model/DdiResult.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/main/java/org/eclipse/hawkbit/ddi/json/model/DdiStatus.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/main/java/org/eclipse/hawkbit/ddi/json/model/DdiUpdateMode.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiActionFeedbackTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiActionHistoryTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiArtifactHashTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiArtifactTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiCancelActionToStopTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiCancelTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiChunkTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiConfigDataTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiConfigTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiConfirmationBaseTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiControllerBaseTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiDeploymentBaseTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiDeploymentTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiMetadataTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiPollingTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiProgressTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiResultTest.java`
- `hawkbit-ddi/hawkbit-ddi-api/src/test/java/org/eclipse/hawkbit/ddi/json/model/DdiStatusTest.java`
- `hawkbit-ddi/hawkbit-ddi-resource/pom.xml`
- `hawkbit-ddi/hawkbit-ddi-resource/src/test/java/org/eclipse/hawkbit/ddi/rest/resource/AbstractDDiApiIntegrationTest.java`
- `hawkbit-ddi/hawkbit-ddi-resource/src/test/java/org/eclipse/hawkbit/ddi/rest/resource/DdiArtifactDownloadTest.java`
- `hawkbit-ddi/hawkbit-ddi-server/pom.xml`
- `hawkbit-ddi/hawkbit-ddi-server/src/main/resources/application.properties`
- `hawkbit-ddi/hawkbit-ddi-server/src/test/java/org/eclipse/hawkbit/app/ddi/AbstractSecurityTest.java`
- `hawkbit-ddi/hawkbit-ddi-starter/pom.xml`
- `hawkbit-ddi/hawkbit-ddi-starter/src/main/java/org/eclipse/hawkbit/autoconfigure/ddi/ControllerSecurityConfiguration.java`
- `hawkbit-dmf/hawkbit-dmf-amqp/src/main/java/org/eclipse/hawkbit/amqp/DmfAmqpDeclarationConfiguration.java`
- `hawkbit-dmf/hawkbit-dmf-amqp/src/main/java/org/eclipse/hawkbit/amqp/DmfApiConfiguration.java`
- `hawkbit-dmf/hawkbit-dmf-amqp/src/test/java/org/eclipse/hawkbit/integration/AmqpMessageHandlerServiceIntegrationTest.java`
- `hawkbit-dmf/hawkbit-dmf-api/pom.xml`
- `hawkbit-mcp/hawkbit-mcp-server/pom.xml`
- `hawkbit-mcp/hawkbit-mcp-server/src/main/java/org/eclipse/hawkbit/mcp/server/McpServerStart.java`
- `hawkbit-mcp/hawkbit-mcp-starter/pom.xml`
- `hawkbit-mcp/hawkbit-mcp-starter/src/main/java/org/eclipse/hawkbit/mcp/server/config/HawkbitMcpProperties.java`
- `hawkbit-mgmt/hawkbit-mgmt-api/src/main/java/org/eclipse/hawkbit/mgmt/json/model/action/MgmtActionConfirmationRequestBodyPut.java`
- `hawkbit-mgmt/hawkbit-mgmt-api/src/main/java/org/eclipse/hawkbit/mgmt/json/model/distributionset/MgmtActionType.java`
- `hawkbit-mgmt/hawkbit-mgmt-api/src/main/java/org/eclipse/hawkbit/mgmt/json/model/distributionset/MgmtCancelationType.java`
- `hawkbit-mgmt/hawkbit-mgmt-api/src/test/java/org/eclipse/hawkbit/mgmt/json/model/AuditFieldSerializationTest.java`
- `hawkbit-mgmt/hawkbit-mgmt-api/src/test/java/org/eclipse/hawkbit/mgmt/json/model/distributionset/MgmtTargetAssignmentResponseBodyTest.java`
- `hawkbit-mgmt/hawkbit-mgmt-resource/pom.xml`
- `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/MgmtBasicAuthResourceTest.java`
- `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/MgmtTargetResourceTest.java`
- `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/MgmtTenantManagementResourceTest.java`
- `hawkbit-mgmt/hawkbit-mgmt-resource/src/test/java/org/eclipse/hawkbit/mgmt/rest/resource/util/ResourceUtility.java`
- `hawkbit-mgmt/hawkbit-mgmt-server/pom.xml`
- `hawkbit-mgmt/hawkbit-mgmt-server/src/main/java/org/eclipse/hawkbit/app/mgmt/ErrorController.java`
- `hawkbit-mgmt/hawkbit-mgmt-server/src/main/resources/application.properties`
- `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/AbstractSecurityTest.java`
- `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/CorsTest.java`
- `hawkbit-mgmt/hawkbit-mgmt-server/src/test/java/org/eclipse/hawkbit/app/mgmt/PreAuthorizeEnabledTest.java`
- `hawkbit-mgmt/hawkbit-mgmt-starter/pom.xml`
- `hawkbit-monolith/hawkbit-update-server/pom.xml`
- `hawkbit-monolith/hawkbit-update-server/src/main/java/org/eclipse/hawkbit/app/ErrorController.java`
- `hawkbit-monolith/hawkbit-update-server/src/main/resources/application.properties`
- `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/AbstractSecurityTest.java`
- `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/CorsTest.java`
- `hawkbit-monolith/hawkbit-update-server/src/test/java/org/eclipse/hawkbit/app/PreAuthorizeEnabledTest.java`
- `hawkbit-ql-jpa/pom.xml`
- `hawkbit-ql-jpa/src/test/java/org/eclipse/hawkbit/ql/jpa/SpecificationBuilderTest.java`
- `hawkbit-repository/hawkbit-repository-api/src/main/java/org/eclipse/hawkbit/repository/DeploymentManagement.java`
- `hawkbit-repository/hawkbit-repository-api/src/main/java/org/eclipse/hawkbit/repository/event/remote/AbstractRemoteEvent.java`
- `hawkbit-repository/hawkbit-repository-api/src/main/java/org/eclipse/hawkbit/repository/event/remote/entity/AbstractActionEvent.java`
- `hawkbit-repository/hawkbit-repository-api/src/main/java/org/eclipse/hawkbit/repository/event/remote/entity/RemoteEntityEvent.java`
- `hawkbit-repository/hawkbit-repository-core/src/main/java/org/eclipse/hawkbit/event/EventJacksonMessageConverter.java`
- `hawkbit-repository/hawkbit-repository-core/src/main/java/org/eclipse/hawkbit/event/EventPublisherConfiguration.java`
- `hawkbit-repository/hawkbit-repository-core/src/main/java/org/eclipse/hawkbit/event/EventType.java`
- `hawkbit-repository/hawkbit-repository-jpa-eclipselink/pom.xml`
- `hawkbit-repository/hawkbit-repository-jpa-eclipselink/src/main/java/org/eclipse/hawkbit/repository/jpa/HawkbitEclipseLinkJpaDialect.java`
- `hawkbit-repository/hawkbit-repository-jpa-eclipselink/src/main/java/org/eclipse/hawkbit/repository/jpa/JpaConfiguration.java`
- `hawkbit-repository/hawkbit-repository-jpa-flyway/pom.xml`
- `hawkbit-repository/hawkbit-repository-jpa-flyway/src/main/java/org/eclipse/hawkbit/autoconfigure/repository/jpa/flyway/HawkbitFlywayAutoConfiguration.java`
- `hawkbit-repository/hawkbit-repository-jpa-hibernate/pom.xml`
- `hawkbit-repository/hawkbit-repository-jpa-hibernate/src/main/java/org/eclipse/hawkbit/repository/jpa/JpaConfiguration.java`
- `hawkbit-repository/hawkbit-repository-jpa-hibernate/src/main/java/org/eclipse/hawkbit/repository/jpa/TenantIdentifier.java`
- `hawkbit-repository/hawkbit-repository-jpa-init/pom.xml`
- `hawkbit-repository/hawkbit-repository-jpa/pom.xml`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/HawkbitBaseRepositoryFactoryBean.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/JpaRepositoryConfiguration.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/SystemManagementCacheKeyGenerator.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/acm/AccessController.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/management/JpaDeploymentManagement.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/management/JpaSystemManagement.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/repository/ACMRepository.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/repository/BaseEntityRepository.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/repository/BaseEntityRepositoryACM.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/repository/HawkbitBaseRepository.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/repository/JpaSpecificationEntityGraphExecutor.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/repository/NoCountSliceRepository.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/main/java/org/eclipse/hawkbit/repository/jpa/repository/TargetRepository.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/ql/rsql/VirtualPropertyResolverTest.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/AbstractJpaIntegrationTest.java`
- `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/event/RepositoryEntityEventTest.java`
- `hawkbit-repository/hawkbit-repository-test/pom.xml`
- `hawkbit-repository/hawkbit-repository-test/src/main/java/org/eclipse/hawkbit/repository/test/util/AbstractIntegrationTest.java`
- `hawkbit-rest/hawkbit-rest-core/pom.xml`
- `hawkbit-rest/hawkbit-rest-core/src/test/java/org/eclipse/hawkbit/rest/AbstractRestIntegrationTest.java`
- `hawkbit-sdk/hawkbit-sdk-commons/pom.xml`
- `hawkbit-sdk/hawkbit-sdk-commons/src/main/java/org/eclipse/hawkbit/sdk/Controller.java`
- `hawkbit-sdk/hawkbit-sdk-commons/src/main/java/org/eclipse/hawkbit/sdk/HawkbitClient.java`
- `hawkbit-sdk/hawkbit-sdk-commons/src/main/java/org/eclipse/hawkbit/sdk/HawkbitServer.java`
- `hawkbit-sdk/hawkbit-sdk-commons/src/main/java/org/eclipse/hawkbit/sdk/Tenant.java`
- `hawkbit-sdk/hawkbit-sdk-demo/pom.xml`
- `hawkbit-sdk/hawkbit-sdk-demo/src/main/java/org/eclipse/hawkbit/sdk/demo/dmf/DmfApp.java`
- `hawkbit-sdk/hawkbit-sdk-device/pom.xml`
- `hawkbit-sdk/hawkbit-sdk-dmf/pom.xml`
- `hawkbit-sdk/hawkbit-sdk-dmf/src/main/java/org/eclipse/hawkbit/sdk/dmf/amqp/Amqp.java`
- `hawkbit-sdk/hawkbit-sdk-mgmt/pom.xml`
- `hawkbit-sdk/pom.xml`
- `hawkbit-ui/pom.xml`
- `hawkbit-ui/src/main/java/org/eclipse/hawkbit/ui/view/TargetFilterQueryView.java`
- `hawkbit-ui/src/main/java/org/eclipse/hawkbit/ui/view/TargetView.java`
- `pom.xml`

### Kept patches

1. **UNKNOWN** for COMPILE Node.java (model call 2, attempt 1, US$0.03)
   - Files: `hawkbit-ql-jpa/src/main/java/org/eclipse/hawkbit/ql/Node.java`
   - Why: Newer Lombok rejects the imported `@Builder` when the generated builder is named "Builder". Using fully-qualified `@lombok.Builder` keeps the `Comparison.Builder` API unchanged.
2. **UNKNOWN** for COMPILE HibernateUtils.java (model call 5, attempt 2, US$0.09)
   - Files: `hawkbit-ql-jpa/src/main/java/org/eclipse/hawkbit/ql/jpa/utils/HibernateUtils.java`
   - Why: Hibernate 7 renamed QuerySqmImpl to SqmQueryImpl. Translators now need a SqlAstCreationContext (the session factory's SqlTranslationEngine). createJdbcParameterBindings no longer takes the metamodel or tableGroup arguments.
3. **MODULE_RELOCATION** for COMPILE SpecificationBuilderTest.java (model call 7, attempt 1, US$0.20)
   - Files: `pom.xml`
   - Why: The import is already correct for Boot 4. `FlywayAutoConfiguration` now lives in the spring-boot-flyway module, so this adds `spring-boot-starter-flyway` with test scope.
4. **MODULE_RELOCATION** for COMPILE StaticAuthenticationProvider.java (model call 9, attempt 1, US$0.11)
   - Files: `pom.xml`
   - Why: The import is already correct for Boot 4. `SecurityProperties` now lives in the `spring-boot-security` module, which `spring-boot-starter-security` brings in.
5. **MODULE_RELOCATION** for COMPILE DefaultTenantConfiguration.java (model call 18, attempt 3, US$0.15)
   - Files: `hawkbit-core/src/main/java/org/eclipse/hawkbit/tenancy/DefaultTenantConfiguration.java`, `pom.xml`
   - Why: Boot 4 moved WebMvcObservationAutoConfiguration into the spring-boot-webmvc module. The new package is `org.springframework.boot.webmvc.autoconfigure`, so the import changes and the webmvc starter is added.

## Errors left

5 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 9 | US$0.11 |
| fix | 17 | US$2.50 |
| report | 1 | US$0.08 |
| **Total** | **27** | **US$2.69** |

419715 input and 50596 output tokens.

---

Run `20261203-094410-92be`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
