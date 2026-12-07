# UpgradeBench results, 2026-12-07-2

25 Spring Boot 3.5 Maven apps, each upgraded at a pinned commit to Spring Boot 4 in two modes: **recipe only** (OpenRewrite recipe and the project's formatter, no AI) and **recipe + Ferryman** (plus the fix loop with Claude). By size: 9 small, 13 medium, 3 large. 5 apps are heldout: never used while tuning prompts or guidance. Generated from `summary.json`. Ferryman 0.2.0-SNAPSHOT.

## Headline

Each row compares the same apps in both modes: the apps of that group with a green baseline and both modes run.

| Apps | Recipe only: compiling | Recipe only: green | Ferryman: compiling | Ferryman: green | Test-weakening patches refused | Median cost per app | Median time per app |
|---|---|---|---|---|---|---|---|
| Tuning (20) | 15% (3/20) | 15% (3/20) | 70% (14/20) | 50% (10/20) | 1 | US$0.36 | 2m 4s |
| Heldout (5) | 0% (0/5) | 0% (0/5) | 20% (1/5) | 0% (0/5) | 0 | US$0.54 | 2m 40s |
| All (25) | 12% (3/25) | 12% (3/25) | 60% (15/25) | 40% (10/25) | 1 | US$0.39 | 2m 11s |

Cost and time are for recipe + Ferryman, the upgrade only (without the baseline build). Apps whose baseline was red, or that failed before the upgrade, are left out of both columns.

## 2026-12-03 → Ferryman 0.2.0-SNAPSHOT on the same apps

Recipe + Ferryman on the tuning apps that ran in both: the run of `2026-12-03` and this run. Apps whose baseline was red, or that failed before the upgrade, in either run are left out of the counts.

ebsconet, hawkbit, kfz, netzgrafik, swim-dispatch were heldout in 2026-12-03 and are tuning apps now, so they count as tuning in both columns.

| Apps | Green: 2026-12-03 | Green: Ferryman 0.2.0-SNAPSHOT | Compiling: 2026-12-03 | Compiling: Ferryman 0.2.0-SNAPSHOT | Median cost: 2026-12-03 | Median cost: Ferryman 0.2.0-SNAPSHOT | Median time: 2026-12-03 | Median time: Ferryman 0.2.0-SNAPSHOT |
|---|---|---|---|---|---|---|---|---|
| Tuning (20) | 40% (8/20) | 50% (10/20) | 65% (13/20) | 70% (14/20) | US$0.35 | US$0.36 | 2m 48s | 2m 4s |

| App | 2026-12-03 | Ferryman 0.2.0-SNAPSHOT | Change | Kept patches: 2026-12-03 | Kept patches: Ferryman 0.2.0-SNAPSHOT | Cost: 2026-12-03 | Cost: Ferryman 0.2.0-SNAPSHOT |
|---|---|---|---|---|---|---|---|
| banking-system | PARTIAL, 60/60 tests, 17 failing | PARTIAL, 60/60 tests, 17 failing | same | JACKSON_3 1, UNKNOWN 1 | JACKSON_3 1, UNKNOWN 1 | US$2.73 | US$2.92 |
| basta | PARTIAL, 151/286 tests, 22 failing | PARTIAL, doesn't compile | worse | JACKSON_3 2, UNKNOWN 6 | JACKSON_3 1, SPRING_FRAMEWORK_7 2, UNKNOWN 3 | US$0.85 | US$0.55 |
| cron-validator | GREEN, 91/91 tests | GREEN, 91/91 tests | same | MODULE_RELOCATION 1 | MODULE_RELOCATION 1 | US$0.08 | US$0.08 |
| ebsconet | BLOCKED, doesn't compile | PARTIAL, doesn't compile | same |  | BUILD_CONFIG 1 | US$0.43 | US$0.14 |
| efm-kosmos | PARTIAL, 84/99 tests, 18 failing | PARTIAL, 99/99 tests, 12 failing | same | DEPENDENCY_VERSION 1, MODULE_RELOCATION 1 | BUILD_CONFIG 1, DEPENDENCY_VERSION 1, MODULE_RELOCATION 1 | US$0.48 | US$0.33 |
| emerald | GREEN, 28/28 tests | GREEN, 28/28 tests | same |  |  | US$0.01 | US$0.02 |
| hawkbit | PARTIAL, doesn't compile, 7/1762 tests | PARTIAL, doesn't compile, 7/1762 tests | same | MODULE_RELOCATION 3, UNKNOWN 2 | MODULE_RELOCATION 2, UNKNOWN 2 | US$2.69 | US$2.82 |
| jag-scss | GREEN, 44/44 tests | PARTIAL, 36/44 tests, 32 failing | worse | DEPENDENCY_VERSION 1, UNKNOWN 1 | SPRING_FRAMEWORK_7 1 | US$0.24 | US$1.74 |
| kfz | GREEN, 32/32 tests | GREEN, 32/32 tests | same |  |  | US$0.01 | US$0.01 |
| messaging-lib | PARTIAL, 38/46 tests, 1 failing | PARTIAL, doesn't compile | worse | JACKSON_3 5 | JACKSON_3 4 | US$1.50 | US$1.05 |
| netzgrafik | PARTIAL, doesn't compile | PARTIAL, doesn't compile | same | MODULE_RELOCATION 2 | MODULE_RELOCATION 2 | US$0.21 | US$0.15 |
| octri-auth | GREEN, 88/88 tests | GREEN, 88/88 tests | same | JACKSON_3 1, MODULE_RELOCATION 2, SPRING_SECURITY_7 7 | JACKSON_3 1, MODULE_RELOCATION 2, SPRING_SECURITY_7 8 | US$1.02 | US$1.29 |
| oebs-fullmakt | GREEN, 42/42 tests | GREEN, 42/42 tests | same | JACKSON_3 1, UNKNOWN 3 | JACKSON_3 1, SPRING_FRAMEWORK_7 3 | US$0.27 | US$0.28 |
| pcss-criminal | PARTIAL, doesn't compile, 6/77 tests | GREEN, 77/77 tests | better | SPRING_SECURITY_7 1, UNKNOWN 1 | JACKSON_3 1, SPRING_FRAMEWORK_7 1, SPRING_SECURITY_7 1, UNKNOWN 1 | US$0.37 | US$0.74 |
| petclinic-rest | PARTIAL, doesn't compile | GREEN, 216/216 tests | better | UNKNOWN 1 | BUILD_CONFIG 1, JACKSON_3 1, SPRING_FRAMEWORK_7 1 | US$0.52 | US$0.27 |
| promregator | BLOCKED, doesn't compile | PARTIAL, doesn't compile | same |  | BUILD_CONFIG 1, MODULE_RELOCATION 1, SPRING_SECURITY_7 1, UNKNOWN 5 | US$0.04 | US$1.07 |
| spring-addons | PARTIAL, doesn't compile | PARTIAL, 2/416 tests, 2 failing | better | SPRING_SECURITY_7 2 | MODULE_RELOCATION 1, SPRING_SECURITY_7 2 | US$0.43 | US$0.42 |
| spring-jwt | GREEN, 14/14 tests | GREEN, 14/14 tests | same | MODULE_RELOCATION 1 | MODULE_RELOCATION 1 | US$0.07 | US$0.07 |
| student-mgmt | PARTIAL, 122/122 tests, 3 failing | GREEN, 122/122 tests | better | JACKSON_3 1, SPRING_SECURITY_7 1 | JACKSON_3 2, SPRING_SECURITY_7 1 | US$0.34 | US$0.39 |
| swim-dispatch | GREEN, 39/39 tests | GREEN, 39/39 tests | same |  |  | US$0.02 | US$0.01 |

Change compares the end state: green, then compiling, then upgraded but not compiling, then not upgraded. Two runs that end the same way can still differ in what they fixed.

## Per app

| App | Size | Features | Recipe only | Recipe + Ferryman | Kept patches | Cost |
|---|---|---|---|---|---|---|
| argos-service (heldout) | medium | web, webflux, mongodb, security, oauth2, actuator, openapi-generator | RED, doesn't compile | PARTIAL, doesn't compile | BUILD_CONFIG 1, JACKSON_3 2, MODULE_RELOCATION 1, SPRING_SECURITY_7 1 | US$0.62 |
| banking-system | small | web, jpa, redis, flyway, validation, security | RED, doesn't compile | PARTIAL, 60/60 tests, 17 failing | JACKSON_3 1, UNKNOWN 1 | US$2.92 |
| basta | large | web, jpa, security, jackson | RED, doesn't compile | PARTIAL, doesn't compile | JACKSON_3 1, SPRING_FRAMEWORK_7 2, UNKNOWN 3 | US$0.55 |
| cron-validator | small | web, thymeleaf, amqp, quartz, actuator | RED, doesn't compile | GREEN, 91/91 tests | MODULE_RELOCATION 1 | US$0.08 |
| digital-twin-registry (heldout) | medium | web, jpa, security, oauth2-resource-server, validation, actuator, jetty, liquibase, openapi-generator | RED, doesn't compile | BLOCKED, doesn't compile |  | US$0.00 |
| ebsconet | small | web, jpa, cache, validation, actuator | RED, doesn't compile | PARTIAL, doesn't compile | BUILD_CONFIG 1 | US$0.14 |
| efm-kosmos | medium | webflux, mail, validation | RED, doesn't compile | PARTIAL, 99/99 tests, 12 failing | BUILD_CONFIG 1, DEPENDENCY_VERSION 1, MODULE_RELOCATION 1 | US$0.33 |
| emerald | small | web, jpa, redis, jdbc, validation, actuator, security | GREEN, 28/28 tests | GREEN, 28/28 tests |  | US$0.02 |
| eventr (heldout) | medium | kotlin, web, jpa, security, mail, websocket, validation | RED, doesn't compile | PARTIAL, doesn't compile | JACKSON_3 1, UNKNOWN 1 | US$0.54 |
| hawkbit | large | web, jpa, hateoas, security, oauth2, validation, jackson | RED, doesn't compile | PARTIAL, doesn't compile, 7/1762 tests | MODULE_RELOCATION 2, UNKNOWN 2 | US$2.82 |
| heartauth-orchestrator (heldout) | medium | web, jpa, redis, security, oauth2-resource-server, validation, actuator, openapi-generator | RED, doesn't compile | PARTIAL, 173/173 tests, 6 failing | SPRING_SECURITY_7 2, UNKNOWN 1 | US$0.78 |
| jag-scss | medium | web, soap, actuator, security, jackson | RED, doesn't compile | PARTIAL, 36/44 tests, 32 failing | SPRING_FRAMEWORK_7 1 | US$1.74 |
| kfz | small | web | GREEN, 32/32 tests | GREEN, 32/32 tests |  | US$0.01 |
| messaging-lib | small | mail, jackson | RED, doesn't compile | PARTIAL, doesn't compile | JACKSON_3 4 | US$1.05 |
| netzgrafik | medium | web, jooq, security, oauth2-resource-server, actuator, flyway | RED, doesn't compile | PARTIAL, doesn't compile | MODULE_RELOCATION 2 | US$0.15 |
| neusta-kotlin (heldout) | small | kotlin, web, jackson | RED, doesn't compile | PARTIAL, doesn't compile | BUILD_CONFIG 1 | US$0.19 |
| octri-auth | medium | security, saml2, jpa, mustache, mail, validation, actuator | RED, doesn't compile | GREEN, 88/88 tests | JACKSON_3 1, MODULE_RELOCATION 2, SPRING_SECURITY_7 8 | US$1.29 |
| oebs-fullmakt | small | web, jpa, jackson, actuator | RED, doesn't compile | GREEN, 42/42 tests | JACKSON_3 1, SPRING_FRAMEWORK_7 3 | US$0.28 |
| pcss-criminal | medium | soap, security, jackson | RED, doesn't compile, 6/77 tests | GREEN, 77/77 tests | JACKSON_3 1, SPRING_FRAMEWORK_7 1, SPRING_SECURITY_7 1, UNKNOWN 1 | US$0.74 |
| petclinic-rest | medium | web, jpa, jdbc, security, validation, cache, aop, actuator | RED, doesn't compile | GREEN, 216/216 tests | BUILD_CONFIG 1, JACKSON_3 1, SPRING_FRAMEWORK_7 1 | US$0.27 |
| promregator | medium | web, security, thymeleaf, actuator, cache | RED, doesn't compile | PARTIAL, doesn't compile | BUILD_CONFIG 1, MODULE_RELOCATION 1, SPRING_SECURITY_7 1, UNKNOWN 5 | US$1.07 |
| spring-addons | large | security, oauth2, web, webflux, jpa, thymeleaf, cache, aop, actuator | RED, doesn't compile | PARTIAL, 2/416 tests, 2 failing | MODULE_RELOCATION 1, SPRING_SECURITY_7 2 | US$0.42 |
| spring-jwt | small | web, security, jpa, validation | RED, doesn't compile | GREEN, 14/14 tests | MODULE_RELOCATION 1 | US$0.07 |
| student-mgmt | medium | web, jpa, validation, security | RED, doesn't compile | GREEN, 122/122 tests | JACKSON_3 2, SPRING_SECURITY_7 1 | US$0.39 |
| swim-dispatch | medium | web, jpa, mail, actuator, messaging, spring-cloud | GREEN, 39/39 tests | GREEN, 39/39 tests |  | US$0.01 |

## Failure classes seen

Error groups the fix loop classified in recipe + Ferryman mode, across all apps.

| Class | Error groups | Apps | Kept patches |
|---|---|---|---|
| UNKNOWN | 24 | 9 | 14 |
| JACKSON_3 | 20 | 10 | 15 |
| MODULE_RELOCATION | 19 | 10 | 12 |
| SPRING_SECURITY_7 | 17 | 7 | 16 |
| BUILD_CONFIG | 13 | 7 | 6 |
| JACKSON2_ONLY_LIBRARY | 13 | 4 | 0 |
| DEPENDENCY_VERSION | 9 | 3 | 1 |
| SPRING_FRAMEWORK_7 | 9 | 6 | 8 |
| TEST_SUPPORT | 1 | 1 | 0 |

## Notes

- Kotlin support was added in v0.2, motivated by promregator and by Kotlin being common in Spring apps; it was
  checked only on a fixture before the heldout run.
- The comparison's earlier column is the 2026-12-03 run, made with Ferryman v0.1 (before results recorded a
  version).
- The five apps that were heldout in v0.1 (kfz, ebsconet, netzgrafik, swim-dispatch, hawkbit) are tuning apps in
  v0.2, and some v0.2 guidance came from what they showed in v0.1 (ebsconet: openapi-generator; netzgrafik:
  zjsonpatch; hawkbit: module moves). Their v0.1 → v0.2 change is not an unbiased measure; the v0.2 heldout set is.
- JACKSON2_ONLY_LIBRARY blocks calls into libraries that only take Jackson 2 instead of patching them, by choice:
  basta (networknt json-schema) and messaging-lib (Twilio) end with such a call blocked where v0.1 had patched it.
- Each app ran once per mode, and the fix loop's patches vary between runs: jag-scss went from green in v0.1 to red
  in a first v0.2 run partly because the model wrote a different SoapConfig patch. One app's change between columns
  can be noise; the totals are the better signal.
- A first v0.2 tuning run (2026-12-07, US$13.40) found four Ferryman gaps (test failures revealed by a fix judged as
  new, root causes missing from test errors, no place for a new Jackson config class, the All row label). They were
  fixed and the tuning apps run again; these results are from that second run.
- The second tuning run (2026-12-07-2) showed one more gap: when the model's patch was rejected for new test
  failures, it saw only "Failed to load ApplicationContext", not the cause from the test reports (jag-scss, after
  raising its log4j pin). That was fixed before the heldout run, so the tuning results predate it and the heldout
  results include it.
- digital-twin-registry never reached the recipe: Ferryman upgraded in a git worktree, and the app's
  git-commit-id-maven-plugin 5.0.0 uses a JGit that can't read a worktree's packed objects ("Could not get HEAD
  Ref"). That is a Ferryman bug, fixed after this run by upgrading in a local clone instead; the heldout numbers
  predate the fix.
- Both Kotlin heldout apps (eventr, neusta-kotlin) stopped at a Kotlin test file that needed a change, which v0.2
  blocks by design and reports with the diff to apply by hand.
- heartauth-orchestrator stopped at Spring Cloud 2025.1.x, which doesn't support Spring Boot 4.2 yet.

- **argos-service** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE JsonMapperTest.java:34: model says a person must decide: Jackson 3 has no `JavaTimeModule`, because java.time support is built into databind. `JsonMapperConfig.dateTimeModule()` is gone too. Fixing `testNotNull` and the injected module field would change what the test checks. Options: 1. ...
- **banking-system** (recipe + Ferryman): PARTIAL, cost budget reached (US$2.902212 of US$3.00 spent)
  - Blocked: TEST com.banking.security.JwtServiceTest#extractEmail_shouldReturnNullForNullToken: no kept fix after 4 attempts
  - Blocked: TEST com.banking.controller.UserControllerTest#register_shouldReturnCreated: model says a person must decide: Attempt 12 fixed this test. The reported "new" errors are probably the same cache failure in AccountControllerTest, TransactionControllerTest and JwtServiceTest, which I cannot edit. Opti...
  - Blocked: TEST com.banking.controller.TransactionControllerTest#getTransactionById_shouldReturnOk: no kept fix after 4 attempts
- **basta** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE ValidationHelper.java:57: JACKSON2_ONLY_LIBRARY needs a person to decide: networknt json-schema-validator only accepts Jackson 2 types, so this call can't move to Jackson 3. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library ...
- **digital-twin-registry** (recipe + Ferryman): BLOCKED, stage 1 failed: OpenRewrite recipe
- **ebsconet** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: COMPILE ModEbsconetSpringConfiguration.java:12: JACKSON2_ONLY_LIBRARY needs a person to decide: Library's JsonNullableModule is a Jackson 2 module, incompatible with Jackson 3 JacksonModule bean type.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectM...
- **efm-kosmos** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST LauncherSteps.java:26: model says a person must decide: The spy is declared in the Cucumber Spring configuration class, which is not in the editable list. The recipe probably turned `@SpyBean` into `@MockitoSpyBean` there. That annotation is silently ignored on `@Configuration` classes, so t...
- **eventr** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE UserFixtureTest.kt:46: Kotlin test file needs a change; Ferryman can't verify Kotlin tests yet. Option: apply this change by hand: --- a/src/test/kotlin/com/eventr/config/UserFixtureTest.kt +++ b/src/test/kotlin/com/eventr/config/UserFixtureTest.kt @@ -42,7 +42,7 @@ class UserFixtureTest ...
- **hawkbit** (recipe + Ferryman): PARTIAL, cost budget reached (US$2.734704 of US$3.00 spent)
  - Blocked: COMPILE DefaultTenantConfiguration.java:24: no kept fix after 4 attempts
  - Blocked: COMPILE DefaultTenantConfiguration.java:25: no kept fix after 4 attempts
  - Blocked: COMPILE DefaultTenantConfiguration.java:26: model says a person must decide: The classes moved to `org.springframework.boot.data.metrics` in the `spring-boot-data-commons` module. No starter provides only that module, and only the root pom.xml is editable. Options: 1. Add `spring-boot-data-common...
- **heartauth-orchestrator** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST knemognition.heartauth.orchestrator.security.SecurityJwtIntegrationTest#shouldIssueAndVerifyEs256Token: model says a person must decide: Spring Cloud 2025.1.5 does not support Boot 4.2.0. Fixing this needs a change to the BOM import or the parent version, and both are outside `<dependencies>...
  - Blocked: TEST knemognition.heartauth.orchestrator.tenants.app.TenantsModuleIntegrationTest#shouldPersistHashedApiKeyAlongsideTenant: model says a person must decide: Spring Cloud 2025.1.5 does not support Boot 4.2.0. Fixing this means editing the dependencyManagement BOM or the parent version, and neither...
  - Blocked: TEST knemognition.heartauth.orchestrator.OrchestratorApplicationTests#shouldExposeMobileWellKnownJwk: model says a person must decide: Spring Cloud 2025.1.5 supports only Boot 4.0.x and 4.1.x, but the project uses Boot 4.2.0. I can't confirm which Spring Cloud release supports 4.2, and a wrong gu...
- **jag-scss** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST FileControllerTests.java:32: model says a person must decide: The `log4j2.version=2.17.1` pin breaks logging. Removing it needs `--allow-build-edits`. Bumping it to 2.25.3 (attempt 5) fixes logging but exposes ApplicationContext load failures with an unknown cause. Options: 1. Allow build ed...
  - Blocked: TEST FileControllerTests.java:32: no kept fix after 4 attempts
  - Blocked: TEST CourtController.java:180: model says a person must decide: The root cause is the `log4j2.version=2.17.1` override in pom.xml. It pins an old log4j-api that fails to initialize under Spring Framework 7's commons-logging. Changing that property is rejected without `--allow-build-edits`. Option...
  - Blocked: TEST ca.bc.gov.open.scss.CommonTests#initializationError: model says a person must decide: Pinned log4j 2.17.1 breaks commons-logging. Raising it to the Boot-managed version (2.25.3) fixes this, but exposes a separate ApplicationContext failure whose root cause isn't shown. Options: 1. Accept log...
  - Blocked: OTHER : model says a person must decide: The `log4j2.version=2.17.1` pin overrides the Boot 4 BOM and probably causes the `StatusLogger` failure. Changing that property is a build edit, which was rejected. Options: 1. Re-run with `--allow-build-edits` to remove the pin, or raise it to the BOM's l...
- **messaging-lib** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE TwilioHelper.java:10: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe rewrote Twilio helper to Jackson 3, but Twilio SDK only uses Jackson 2. Jackson 3 is absent.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library bri...
  - Blocked: COMPILE TwilioHelper.java:12: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe rewrote Twilio helper imports to Jackson 3; Twilio SDK only provides Jackson 2, so tools.jackson is missing.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` ...
  - Blocked: COMPILE TwilioHelper.java:13: model says a person must decide: Twilio SDK 12.x's `Message.fromJson` needs a Jackson 2 `com.fasterxml` `ObjectMapper`. The recipe moved `TwilioHelper` and the read-only `TwilioPhoneNumberDeserializer` to Jackson 3, which Twilio can't use. Options: 1. Allow editing t...
  - Blocked: COMPILE TwilioHelper.java:14: model says a person must decide: Twilio SDK 12.x's `Message.fromJson` takes a Jackson 2 `com.fasterxml...ObjectMapper`, so the Jackson 3 migration here cannot compile. Fixing it also needs edits to `TwilioPhoneNumberDeserializer`, which is read-only. Options: 1. Reve...
  - Blocked: COMPILE TwilioHelper.java:27: JACKSON2_ONLY_LIBRARY needs a person to decide: ObjectMapper is unresolved in a Twilio helper; the Twilio SDK needs a Jackson 2 ObjectMapper, not Jackson 3.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the li...
  - Blocked: COMPILE TwilioPhoneNumberDeserializer.java:14: model says a person must decide: The Twilio SDK's `Message.fromJson` only accepts a Jackson 2 `com.fasterxml` `ObjectMapper`, which attempt 9 showed. This deserializer, and `TwilioHelper` (not editable here), must stay on Jackson 2. Options: 1. Rever...
  - Blocked: COMPILE TwilioPhoneNumberDeserializer.java:15: JACKSON2_ONLY_LIBRARY needs a person to decide: Twilio PhoneNumber deserializer rewritten to Jackson 3; Twilio SDK uses Jackson 2 types.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the libra...
  - Blocked: COMPILE TwilioPhoneNumberDeserializer.java:25: JACKSON2_ONLY_LIBRARY needs a person to decide: Deserializer for Twilio PhoneNumber, used with Twilio's Jackson 2 Message.fromJson; StdDeserializer is unresolved after the Jackson migration.. Options: keep Jackson 2 for this call site: build the libr...
  - Blocked: COMPILE TwilioSmsDeliveryStrategy.java:10: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe rewrote the JacksonException import to Jackson 3, but the Twilio SDK still throws Jackson 2 exceptions.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `Object...
  - Blocked: COMPILE TwilioHelperTest.java:28: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe rewrote the ObjectMapper import to Jackson 3 in a Twilio test; Twilio needs Jackson 2 and Jackson 3 is absent.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMa...
  - Blocked: COMPILE TwilioTestUtils.java:10: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe moved Twilio test helper imports to Jackson 3; Twilio's Message.fromJson needs a Jackson 2 ObjectMapper.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (...
  - Blocked: COMPILE TwilioTestUtils.java:15: JACKSON2_ONLY_LIBRARY needs a person to decide: ObjectMapper partially rewritten to Jackson 3 in Twilio test utility; Twilio Message.fromJson needs Jackson 2 ObjectMapper.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `Obj...
  - Blocked: COMPILE TwilioTestUtils.java:15: JACKSON2_ONLY_LIBRARY needs a person to decide: The recipe rewrote the Twilio test mapper to Jackson 3, but Twilio's Message.fromJson needs a Jackson 2 ObjectMapper.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMap...
- **netzgrafik** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE JsonHandler.java:81: JACKSON2_ONLY_LIBRARY needs a person to decide: zjsonpatch only accepts Jackson 2 types, so this call can't move to Jackson 3. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) ...
- **neusta-kotlin** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE UploadRequestSender.kt:17: Kotlin test file needs a change; Ferryman can't verify Kotlin tests yet. Option: apply this change by hand: diff --git a/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt b/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt ---...
  - Blocked: COMPILE UploadRequestSender.kt:25: Kotlin test file needs a change; Ferryman can't verify Kotlin tests yet. Option: apply this change by hand: --- a/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt +++ b/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt @@ -14...
- **promregator** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE OAuth2XSUAAEnricher.java:44: model says a person must decide: The SAP token-client 2.x API (`HttpClientFactory`, `DefaultOAuth2TokenService`) needs Apache HttpClient 4. That library is no longer on the classpath, probably because the recipe migrated it to HttpClient 5. pom edits are not a...
  - Blocked: COMPILE OAuth2XSUAAEnricher.java:45: model says a person must decide: The `DefaultOAuth2TokenService` constructor in the SAP java-security token-client on the classpath doesn't accept this HttpClient 5 client. Its signature can't be determined from here, and pom edits aren't allowed. Options: - A...
  - Blocked: COMPILE PromregatorHttpClientFactory.java:22: model says a person must decide: The SAP `HttpClientFactory` probably expects Apache HttpClient 4's `CloseableHttpClient`. HttpClient 4 is no longer on the classpath, and pom edits are not allowed. A person should choose one of these: 1. Add `org.apac...
  - Blocked: COMPILE PromregatorHttpClientFactory.java:34: model says a person must decide: SAP `HttpClientFactory.createClient` returns Apache HttpClient 4 `CloseableHttpClient`. That library (`org.apache.http`) is no longer on the classpath, and pom edits aren't allowed. A person must choose one of these op...
  - Blocked: COMPILE PromregatorHttpClientFactory.java:33: model says a person must decide: The SAP `com.sap.cloud.security.client.HttpClientFactory` interface no longer declares `createClient(ClientIdentity)` with this signature. Its Apache HttpClient type differs from the migrated hc5 imports, or the method...
- **spring-addons** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST ClasspathClaimsTest.java:52: model says a person must decide: Spring Security 7 appears to add a third authority to the JWT authentication, probably a factor authority such as `FACTOR_BEARER`. The fix would change either the `size() == 2` assertion or library code outside my editable files. ...

Tests left out because the sandbox can't run them (they need Docker or a database):

- argos-service: `ArgosServiceApplicationTest`, `AttestationRepositoryTest`, `LayoutRepositoryTest`, `LinkRepositoryTest`, `NodeRepositoryTest`, `PersonalAccountRepositoryTest`, `ReleaseDossierRepositoryTest`, `ReleaseRepositoryTest`, `RoleAssignmentRepositoryTest`, `SecurityConfigTest`, `ServiceAccountProviderServiceTest`, `ServiceAccountRepositoryTest`
- banking-system: `BankingSystemApplicationTests`
- basta: `DatabaseScriptsTest`
- student-mgmt: `StudentManagementSystemApplicationTests`

Recipe-only runs end RED whenever the upgraded app doesn't compile or tests fail: that is what the fix loop is for, so they aren't listed one by one. Each app's `run.json`, report and logs are in its results folder.
