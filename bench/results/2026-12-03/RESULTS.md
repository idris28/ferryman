# UpgradeBench results, 2026-12-03

20 Spring Boot 3.5 Maven apps, each upgraded at a pinned commit to Spring Boot 4 in two modes: **recipe only** (OpenRewrite recipe and the project's formatter, no AI) and **recipe + Ferryman** (plus the fix loop with Claude). By size: 8 small, 9 medium, 3 large. 5 apps are heldout: never used while tuning prompts or guidance. Generated from `summary.json`.

## Headline

Each row compares the same apps in both modes: the apps of that group with a green baseline and both modes run.

| Apps | Recipe only: compiling | Recipe only: green | Ferryman: compiling | Ferryman: green | Test-weakening patches refused | Median cost per app | Median time per app |
|---|---|---|---|---|---|---|---|
| Tuning (15) | 7% (1/15) | 7% (1/15) | 73% (11/15) | 40% (6/15) | 0 | US$0.37 | 2m 48s |
| Heldout (5) | 40% (2/5) | 40% (2/5) | 40% (2/5) | 40% (2/5) | 0 | US$0.21 | 1m 13s |
| All 20 | 15% (3/20) | 15% (3/20) | 65% (13/20) | 40% (8/20) | 0 | US$0.35 | 2m 48s |

Cost and time are for recipe + Ferryman, the upgrade only (without the baseline build). Apps whose baseline was red, or that failed before the upgrade, are left out of both columns.

## Per app

| App | Size | Features | Recipe only | Recipe + Ferryman | Kept patches | Cost |
|---|---|---|---|---|---|---|
| banking-system | small | web, jpa, redis, flyway, validation, security | RED, doesn't compile | PARTIAL, 60/60 tests, 17 failing | JACKSON_3 1, UNKNOWN 1 | US$2.73 |
| basta | large | web, jpa, security, jackson | RED, doesn't compile | PARTIAL, 151/286 tests, 22 failing | JACKSON_3 2, UNKNOWN 6 | US$0.85 |
| cron-validator | small | web, thymeleaf, amqp, quartz, actuator | RED, doesn't compile | GREEN, 91/91 tests | MODULE_RELOCATION 1 | US$0.08 |
| ebsconet (heldout) | small | web, jpa, cache, validation, actuator | RED, doesn't compile | BLOCKED, doesn't compile |  | US$0.43 |
| efm-kosmos | medium | webflux, mail, validation | RED, doesn't compile | PARTIAL, 84/99 tests, 18 failing | MODULE_RELOCATION 1, DEPENDENCY_VERSION 1 | US$0.48 |
| emerald | small | web, jpa, redis, jdbc, validation, actuator, security | GREEN, 28/28 tests | GREEN, 28/28 tests |  | US$0.01 |
| hawkbit (heldout) | large | web, jpa, hateoas, security, oauth2, validation, jackson | RED, doesn't compile | PARTIAL, doesn't compile, 7/1762 tests | MODULE_RELOCATION 3, UNKNOWN 2 | US$2.69 |
| jag-scss | medium | web, soap, actuator, security, jackson | RED, doesn't compile | GREEN, 44/44 tests | DEPENDENCY_VERSION 1, UNKNOWN 1 | US$0.24 |
| kfz (heldout) | small | web | GREEN, 32/32 tests | GREEN, 32/32 tests |  | US$0.01 |
| messaging-lib | small | mail, jackson | RED, doesn't compile | PARTIAL, 38/46 tests, 1 failing | JACKSON_3 5 | US$1.50 |
| netzgrafik (heldout) | medium | web, jooq, security, oauth2-resource-server, actuator, flyway | RED, doesn't compile | PARTIAL, doesn't compile | MODULE_RELOCATION 2 | US$0.21 |
| octri-auth | medium | security, saml2, jpa, mustache, mail, validation, actuator | RED, doesn't compile | GREEN, 88/88 tests | MODULE_RELOCATION 2, JACKSON_3 1, SPRING_SECURITY_7 7 | US$1.02 |
| oebs-fullmakt | small | web, jpa, jackson, actuator | RED, doesn't compile | GREEN, 42/42 tests | JACKSON_3 1, UNKNOWN 3 | US$0.27 |
| pcss-criminal | medium | soap, security, jackson | RED, doesn't compile, 6/77 tests | PARTIAL, doesn't compile, 6/77 tests | UNKNOWN 1, SPRING_SECURITY_7 1 | US$0.37 |
| petclinic-rest | medium | web, jpa, jdbc, security, validation, cache, aop, actuator | RED, doesn't compile | PARTIAL, doesn't compile | UNKNOWN 1 | US$0.52 |
| promregator | medium | web, security, thymeleaf, actuator, cache | RED, doesn't compile | BLOCKED, doesn't compile |  | US$0.04 |
| spring-addons | large | security, oauth2, web, webflux, jpa, thymeleaf, cache, aop, actuator | RED, doesn't compile | PARTIAL, doesn't compile | SPRING_SECURITY_7 2 | US$0.43 |
| spring-jwt | small | web, security, jpa, validation | RED, doesn't compile | GREEN, 14/14 tests | MODULE_RELOCATION 1 | US$0.07 |
| student-mgmt | medium | web, jpa, validation, security | RED, doesn't compile | PARTIAL, 122/122 tests, 3 failing | JACKSON_3 1, SPRING_SECURITY_7 1 | US$0.34 |
| swim-dispatch (heldout) | medium | web, jpa, mail, actuator, messaging, spring-cloud | GREEN, 39/39 tests | GREEN, 39/39 tests |  | US$0.02 |

## Failure classes seen

Error groups the fix loop classified in recipe + Ferryman mode, across all apps.

| Class | Error groups | Apps | Kept patches |
|---|---|---|---|
| UNKNOWN | 48 | 9 | 15 |
| JACKSON_3 | 19 | 7 | 11 |
| MODULE_RELOCATION | 19 | 8 | 10 |
| SPRING_SECURITY_7 | 11 | 4 | 11 |
| DEPENDENCY_VERSION | 5 | 3 | 2 |
| TEST_SUPPORT | 1 | 1 | 0 |

## Notes

- **banking-system** (recipe + Ferryman): PARTIAL, cost budget reached (US$2.696296 of US$3.00 spent)
  - Blocked: TEST com.banking.security.JwtServiceTest#extractEmail_shouldReturnNullForNullToken: model says a person must decide: Boot 4's `@WebMvcTest` no longer adds cache auto-config, so `@EnableCaching` fails in every slice test. Attempts 7/8 fixed JwtServiceTest, but User/Transaction/Account controller t...
  - Blocked: TEST com.banking.controller.UserControllerTest#register_shouldReturnCreated: no kept fix after 4 attempts
  - Blocked: TEST com.banking.controller.TransactionControllerTest#getTransactionById_shouldReturnOk: no kept fix after 4 attempts
- **basta** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST no.nav.aura.basta.metrics.PrometheusMetricsTest#initializationError: model says a person must decide: The `junit-jupiter.version=5.12.1` property pins JUnit 5. Spring Framework 7's `SpringExtension` needs JUnit 6's `junit-jupiter-api`. Fixing this means removing that property or setting it t...
- **ebsconet** (recipe + Ferryman): BLOCKED, every remaining error is blocked or reported
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: COMPILE FundCollection.java:15: model says a person must decide: The failing file is generated by openapi-generator under target/, so any edit is overwritten on the next build. The real fix is in pom.xml, which this class does not allow. Options: (a) add `<useJakartaEe>true</useJakartaEe>` to the...
  - Blocked: COMPILE FundCollection.java:21: model says a person must decide: The error is in a generated file under `target/`. Editing it is pointless because openapi-generator rewrites it on every build. The real fix is in `pom.xml`, which I may not edit for this class. Options: 1. Set `useJakartaEe=true` a...
  - Blocked: COMPILE Fund.java:38: model says a person must decide: Fund.java is generated in target/ and gets overwritten each build. The generator still emits `javax.validation`, but Boot 4 provides only `jakarta.validation`. The real fix is in pom.xml, which this class cannot edit. Options: 1. Set `<useJak...
  - Blocked: COMPILE ExpenseClass.java:12: model says a person must decide: `ExpenseClass.java` is generated by openapi-generator 7.16.0 into `target/`, so any edit is overwritten on the next build. The fix belongs in the `openapi-generator-maven-plugin` configuration in pom.xml, which I may not edit. Options...
  - Blocked: COMPILE Note.java:49: model says a person must decide: `Note.java` is generated by openapi-generator and is rebuilt on every build, so editing it will not last. The generator still writes `javax.validation`, and the real fix is in pom.xml, which I'm not allowed to edit. Options: 1. Allow a pom.xm...
  - Blocked: COMPILE ApiUtil.java:5: model says a person must decide: `ApiUtil.java` is generated into `target/` and gets overwritten on every build, so editing it cannot last. Pom edits are not allowed for this class. A person must choose: 1. Set `useSpringBoot3`/`useJakartaEe=true` in the openapi-generator ...
  - Blocked: COMPILE ExpenseClass.java:101: model says a person must decide: `ExpenseClass.java` is generated by openapi-generator, so editing it is overwritten on rebuild. The generator still emits `javax.validation` imports, and pom.xml edits are not allowed for this error. Options: 1. Allow pom.xml edits t...
  - Blocked: COMPILE FundCollection.java:87: model says a person must decide: The file is generated by openapi-generator (`target/generated-sources`) and still uses `javax.validation`, so any edit would be overwritten on the next build. The real fix belongs in `pom.xml`, which I'm not allowed to edit. Options...
  - Blocked: COMPILE EbsconetOrderLine.java:317: model says a person must decide: The file is generated into `target/` by openapi-generator using `javax.validation`, so any edit is lost on the next build. The real fix is `<useJakartaEe>true</useJakartaEe>` in the generator's `configOptions` in pom.xml, and po...
- **efm-kosmos** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST WebClientJavaArchiveRepositoryTest.java:95: model says a person must decide: The `netty.version=4.1.137.Final` property forces Netty 4.1. Boot 4's reactor-netty needs Netty 4.2 (`MultiThreadIoEventLoopGroup`). No dependency declares this version, and editing the property was rejected without...
  - Blocked: TEST WebClientJavaArchiveRepository.java:78: model says a person must decide: The `netty.version=4.1.137.Final` property pins Netty 4.1, but Reactor Netty in Boot 4 needs Netty 4.2 (`MultiThreadIoEventLoopGroup`). Fixing it means editing that property, which needs `--allow-build-edits`. Options: ...
- **hawkbit** (recipe + Ferryman): PARTIAL, cost budget reached (US$2.613096 of US$3.00 spent)
  - Blocked: COMPILE DefaultTenantConfiguration.java:24: no kept fix after 4 attempts
  - Blocked: COMPILE DefaultTenantConfiguration.java:26: model says a person must decide: The classes moved to `org.springframework.boot.data.metrics` in the `spring-boot-data-commons` module. I don't know of a starter for that module alone, and only the root pom is editable. A person must choose: - add `spri...
  - Blocked: COMPILE DefaultTenantConfiguration.java:92: no kept fix after 4 attempts
- **messaging-lib** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE TwilioHelper.java:10: no kept fix after 4 attempts
  - Blocked: COMPILE TwilioHelper.java:12: model says a person must decide: Twilio 12.x `Message.fromJson` requires a Jackson 2 `ObjectMapper`, so this code cannot move to Jackson 3. Fixing it also means editing the read-only `TwilioPhoneNumberDeserializer`. Options: 1. Revert both files to Jackson 2 (`com.fa...
  - Blocked: COMPILE TwilioHelper.java:13: model says a person must decide: Twilio 12.x's `Message.fromJson` takes a Jackson 2 `ObjectMapper`, which this Jackson 3 code cannot pass. `TwilioPhoneNumberDeserializer` is read-only and already on Jackson 3. Options: 1. Revert both Twilio classes to Twilio's own tr...
  - Blocked: COMPILE TwilioHelper.java:14: model says a person must decide: Twilio's SDK uses Jackson 2: `Message.fromJson` takes a `com.fasterxml` `ObjectMapper`, and no Jackson 3 is on the classpath. A fix also needs the read-only `TwilioPhoneNumberDeserializer`. Options: - Keep Jackson 2 for the Twilio int...
  - Blocked: TEST TwilioHelperTest.java:62: model says a person must decide: Twilio SDK uses Jackson 2, and Boot 4 no longer supplies Jackson 2's `jackson-datatype-jsr310`. The fix belongs in pom or `TwilioTestUtils`, neither of which I may edit. Options: 1. Add test-scoped `com.fasterxml.jackson.datatype:jac...
  - Blocked: OTHER : model says a person must decide: Twilio SDK deserializes with its own Jackson 2 `ObjectMapper`, which needs Jackson 2 `jackson-datatype-jsr310`. Boot 4 no longer brings that in. The fix needs either: (a) editing TwilioHelperTest to register `JavaTimeModule` on its Twilio mapper (file not ...
- **netzgrafik** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE JsonHandler.java:81: model says a person must decide: zjsonpatch 0.4.16 only accepts Jackson 2 `JsonNode`, so `JsonDiff.asJson` cannot take Jackson 3 nodes. Fixing this needs more than import changes. A person must choose one of: 1. Upgrade zjsonpatch to a Jackson 3-compatible version, if...
- **pcss-criminal** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: COMPILE MainPortHealthControllerTest.java:25: model says a person must decide: In Boot 4, `HealthEndpoint.health()` returns `HealthDescriptor`, and `Health` no longer converts to it. Fixing this needs new stubbing code, not just import or type changes, which test-file rules forbid. Options: (a) M...
- **petclinic-rest** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE OwnerDto.java:14: model says a person must decide: `OwnerDto.java` is generated under `target/`, so openapi-generator overwrites any edit on the next build. The real fix is in the openapi-generator-maven-plugin config in `pom.xml`, but pom edits are not allowed for this class. Options: - ...
  - Blocked: COMPILE OwnerDto.java:21: model says a person must decide: `OwnerDto.java` is generated into `target/` and gets overwritten on every build, so editing it cannot fix the error. The real cause is the openapi-generator plugin in `pom.xml`: it emits `javax.*` imports, and pom edits aren't allowed her...
  - Blocked: COMPILE OwnerDto.java:29: model says a person must decide: This file is generated under `target/` and is rebuilt on every Maven run, so editing it will not last. The generator still emits `javax.*` imports. A person must allow a pom.xml change to the openapi-generator-maven-plugin config. Options...
  - Blocked: COMPILE OwnerFieldsDto.java:11: model says a person must decide: The file is generated into `target/` by openapi-generator, so any edit is overwritten on the next build. The real fix is in `pom.xml`, which this class may not edit. Options: - Allow a `pom.xml` edit: add `<useJakartaEe>true</useJak...
  - Blocked: COMPILE UserDto.java:39: model says a person must decide: UserDto.java is generated by openapi-generator under target/, so edits are overwritten on the next build. The generator still emits javax.validation and javax.annotation imports. Options: (a) Allow a pom.xml edit to set `<useJakartaEe>true...
  - Blocked: COMPILE ApiUtil.java:5: model says a person must decide: ApiUtil.java is regenerated by openapi-generator on every build, so editing it will not last. The fix belongs in pom.xml, which this class may not edit. Options: in the openapi-generator plugin configOptions, add `<useSpringBoot3>true</useS...
  - Blocked: COMPILE OwnerFieldsDto.java:62: model says a person must decide: The generator emits `javax.validation` imports, and the target file is regenerated on every build, so editing it won't stick. The real fix is in pom.xml, which is not allowed here. Options: (a) Allow a pom edit to set `useJakartaEe=...
  - Blocked: COMPILE OwnerFieldsDto.java:62: model says a person must decide: This file is generated by openapi-generator using `javax.*` imports, so a manual edit is lost on the next build. The real fix is a pom.xml change, which this class does not allow. Options: 1. Allow a pom.xml edit to set openapi-gene...
  - Blocked: COMPILE OwnerFieldsDto.java:62: model says a person must decide: This file is generated into `target/` by openapi-generator and is overwritten on every build, so editing it cannot fix the error. The generator emits `javax.validation`, which Boot 4 no longer provides. The fix needs a pom.xml chang...
  - Blocked: COMPILE OwnerDto.java:173: model says a person must decide: `OwnerDto.java` is generated under `target/` and is overwritten on every build, so a patch there won't last. The generator still emits `javax.validation`, so `@Min` isn't found. The real fix is in `pom.xml`, which this class may not edit...
  - Blocked: COMPILE ProblemDetailDto.java:116: model says a person must decide: `ProblemDetailDto.java` is generated into `target/` and is rebuilt on every build, so editing it cannot fix the error. The generator still emits `javax.validation`/`javax.annotation` imports. Pom edits are not allowed for this cl...
- **promregator** (recipe + Ferryman): BLOCKED, every remaining error is blocked or reported
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER org.jetbrains.kotlin:kotlin-maven-plugin:2.4.21:compile: no project file to edit for this error (some files need --allow-build-edits)
- **spring-addons** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE SerializationHelper.java:17: model says a person must decide: Boot's `HttpMessageConverters` was deprecated in 4.0 and, as far as I recall, is set for removal in 4.2, so relocating the import probably fails again. Callers share this constructor signature, so choose a converter source: 1. ...
  - Blocked: COMPILE SerializationHelper.java:28: model says a person must decide: Boot's `HttpMessageConverters` moved to `org.springframework.boot.http.converter.autoconfigure` in 4.0. It was deprecated there for removal in 4.2.0, so this 4.2.0 build likely lacks it. Callers pass `ObjectFactory<HttpMessageC...
- **student-mgmt** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST CourseControllerTest.java:311: model says a person must decide: Jackson 3 writes enums with `toString()` by default, so `HttpStatus` now serializes as "400 BAD_REQUEST". The proper fix is outside the editable files. Options: 1. Add `spring.jackson.datatype.enum.write-enums-using-to-string=fa...

Tests left out because the sandbox can't run them (they need Docker or a database):

- banking-system: `BankingSystemApplicationTests`
- basta: `DatabaseScriptsTest`
- student-mgmt: `StudentManagementSystemApplicationTests`

Recipe-only runs end RED whenever the upgraded app doesn't compile or tests fail: that is what the fix loop is for, so they aren't listed one by one. Each app's `run.json`, report and logs are in its results folder.
