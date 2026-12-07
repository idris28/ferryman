## Spring Boot 3.5.13 to 4.2.0

Outcome: **BLOCKED** (recipe-only: the errors left need the fix loop). The build is not green yet: see "Needs a decision" below.

### What changed

- OpenRewrite recipe: 126 files, +1189 -976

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
- [ ] pom.xml: `pom.xml`: recipe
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

### Tests

Executed (run minus skipped): 1762 before, none after.

---

Generated by Ferryman (run `20261207-141305-1d9c`, 0 model call(s), US$0.00). The full report is `report.md` in the run folder.
