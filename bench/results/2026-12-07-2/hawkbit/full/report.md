# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.13 to 4.2.0 on branch `ferryman/boot4` (cost budget reached (US$2.734704 of US$3.00 spent)).

## Summary

The run is **PARTIAL**: it upgraded Spring Boot from 3.5.13 to 4.2.0 on branch `ferryman/boot4` and stopped when it reached the cost budget (US$2.73 of US$3.00 spent), with 6 compile errors still open. Most of the change came from the recipe, which edited 126 files (+1189/−976), and four model fixes were kept on top of it in `Node.java`, `HibernateUtils.java`, `SpecificationBuilderTest.java` and the root `pom.xml`. The most important thing to check is the root `pom.xml` patch from call 9. It adds the spring-boot-security starter to every module only so that `StaticAuthenticationProvider.java` can find `SecurityProperties`, which widens the security dependency well beyond the one module that needs it. That matters because only 7 tests ran after the upgrade, compared with 1830 before, so none of the recipe's changes to security configuration have been exercised. `DefaultTenantConfiguration.java` still does not compile, and the build cannot go green until someone resolves it.

Worth a second look:
- `HibernateUtils.java` now depends on Hibernate 7 internals (`SqmQueryImpl`, `getSqlTranslationEngine()`), which took two attempts to compile and has not been run under any test.
- `SpecificationBuilderTest.java` now excludes Flyway by class name instead of adding the dependency, so confirm that the exclusion still matches the class Boot 4 actually loads.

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
- `pom.xml`: recipe, patch (call 9, MODULE_RELOCATION)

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
- `hawkbit-ql-jpa/src/test/java/org/eclipse/hawkbit/ql/jpa/SpecificationBuilderTest.java`: recipe; assertions unchanged (checked by TestGuard), patch (call 7, MODULE_RELOCATION)
- `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/ql/rsql/VirtualPropertyResolverTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/AbstractJpaIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-repository/hawkbit-repository-jpa/src/test/java/org/eclipse/hawkbit/repository/jpa/event/RepositoryEntityEventTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `hawkbit-rest/hawkbit-rest-core/src/test/java/org/eclipse/hawkbit/rest/AbstractRestIntegrationTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

- [ ] **COMPILE DefaultTenantConfiguration.java:24**: no kept fix after 4 attempts
- [ ] **COMPILE DefaultTenantConfiguration.java:25**: no kept fix after 4 attempts
- [ ] **COMPILE DefaultTenantConfiguration.java:26**: model says a person must decide: The classes moved to `org.springframework.boot.data.metrics` in the `spring-boot-data-commons` module. No starter provides only that module, and only the root pom.xml is editable. Options:
  1. Add `spring-boot-data-commons` (optional) to `hawkbit-core/pom.xml`.
  2. Add `spring-boot-starter-data-jpa` or `spring-boot-starter-data-jdbc` to the root pom. This puts JPA/JDBC in every module and conflicts with EclipseLink.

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
| Fix loop: MODULE_RELOCATION (2 patches) | 2 | +7 -3 |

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
   - Why: Newer Lombok rejects a nested class named "Builder" with a simple-name `@Builder`. Using the full name keeps `Comparison.Builder` unchanged for callers.
2. **UNKNOWN** for COMPILE HibernateUtils.java (model call 5, attempt 2, US$0.09)
   - Files: `hawkbit-ql-jpa/src/main/java/org/eclipse/hawkbit/ql/jpa/utils/HibernateUtils.java`
   - Why: Hibernate 7 renamed QuerySqmImpl to SqmQueryImpl. Translators now take an SqlAstCreationContext, obtained via getSqlTranslationEngine(). createJdbcParameterBindings dropped the metamodel and table-group arguments.
3. **MODULE_RELOCATION** for COMPILE SpecificationBuilderTest.java (model call 7, attempt 1, US$0.20)
   - Files: `hawkbit-ql-jpa/src/test/java/org/eclipse/hawkbit/ql/jpa/SpecificationBuilderTest.java`
   - Why: Module lacks spring-boot-flyway. Excluding Flyway by name keeps the test's intent without adding a Flyway starter to every module via the root pom.
4. **MODULE_RELOCATION** for COMPILE StaticAuthenticationProvider.java (model call 9, attempt 1, US$0.12)
   - Files: `pom.xml`
   - Why: The import is already correct for Boot 4, but `SecurityProperties` now ships in spring-boot-security. Only the root pom is editable, so this adds the starter to every module.

## Errors left

6 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 8 | US$0.13 |
| fix | 17 | US$2.61 |
| report | 1 | US$0.08 |
| **Total** | **26** | **US$2.82** |

422985 input and 56302 output tokens.

---

Run `20261207-141537-6260`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
