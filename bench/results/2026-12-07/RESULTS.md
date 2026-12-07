# UpgradeBench results, 2026-12-07

20 Spring Boot 3.5 Maven apps, each upgraded at a pinned commit to Spring Boot 4 in two modes: **recipe only** (OpenRewrite recipe and the project's formatter, no AI) and **recipe + Ferryman** (plus the fix loop with Claude). By size: 8 small, 9 medium, 3 large. 0 apps are heldout: never used while tuning prompts or guidance. Generated from `summary.json`. Ferryman 0.2.0-SNAPSHOT.

## Headline

Each row compares the same apps in both modes: the apps of that group with a green baseline and both modes run.

| Apps | Recipe only: compiling | Recipe only: green | Ferryman: compiling | Ferryman: green | Test-weakening patches refused | Median cost per app | Median time per app |
|---|---|---|---|---|---|---|---|
| Tuning (19) | 16% (3/19) | 16% (3/19) | 68% (13/19) | 42% (8/19) | 0 | US$0.29 | 2m 17s |
| All 20 | 16% (3/19) | 16% (3/19) | 68% (13/19) | 42% (8/19) | 0 | US$0.29 | 2m 17s |

Cost and time are for recipe + Ferryman, the upgrade only (without the baseline build). Apps whose baseline was red, or that failed before the upgrade, are left out of both columns.

## 2026-12-03 → Ferryman 0.2.0-SNAPSHOT on the same apps

Recipe + Ferryman on the tuning apps that ran in both: the run of `2026-12-03` and this run. Apps whose baseline was red, or that failed before the upgrade, in either run are left out of the counts.

ebsconet, hawkbit, kfz, netzgrafik, swim-dispatch were heldout in 2026-12-03 and are tuning apps now, so they count as tuning in both columns.

| Apps | Green: 2026-12-03 | Green: Ferryman 0.2.0-SNAPSHOT | Compiling: 2026-12-03 | Compiling: Ferryman 0.2.0-SNAPSHOT | Median cost: 2026-12-03 | Median cost: Ferryman 0.2.0-SNAPSHOT | Median time: 2026-12-03 | Median time: Ferryman 0.2.0-SNAPSHOT |
|---|---|---|---|---|---|---|---|---|
| Tuning (19) | 42% (8/19) | 42% (8/19) | 63% (12/19) | 68% (13/19) | US$0.34 | US$0.29 | 2m 48s | 2m 17s |

| App | 2026-12-03 | Ferryman 0.2.0-SNAPSHOT | Change | Kept patches: 2026-12-03 | Kept patches: Ferryman 0.2.0-SNAPSHOT | Cost: 2026-12-03 | Cost: Ferryman 0.2.0-SNAPSHOT |
|---|---|---|---|---|---|---|---|
| banking-system | PARTIAL, 60/60 tests, 17 failing | PARTIAL, 60/60 tests, 17 failing | same | JACKSON_3 1, UNKNOWN 1 | JACKSON_3 1, UNKNOWN 1 | US$2.73 | US$2.12 |
| basta | PARTIAL, 151/286 tests, 22 failing | PARTIAL, doesn't compile | worse | JACKSON_3 2, UNKNOWN 6 | JACKSON_3 1, UNKNOWN 3, SPRING_FRAMEWORK_7 3 | US$0.85 | US$0.63 |
| cron-validator | GREEN, 91/91 tests | GREEN, 91/91 tests | same | MODULE_RELOCATION 1 | MODULE_RELOCATION 1 | US$0.08 | US$0.08 |
| ebsconet | BLOCKED, doesn't compile | PARTIAL, doesn't compile | same |  | BUILD_CONFIG 1 | US$0.43 | US$0.15 |
| efm-kosmos | PARTIAL, 84/99 tests, 18 failing | PARTIAL, 84/99 tests, 18 failing | same | MODULE_RELOCATION 1, DEPENDENCY_VERSION 1 | MODULE_RELOCATION 1, DEPENDENCY_VERSION 1 | US$0.48 | US$0.61 |
| emerald | GREEN, 28/28 tests | GREEN, 28/28 tests | same |  |  | US$0.01 | US$0.02 |
| hawkbit | PARTIAL, doesn't compile, 7/1762 tests | PARTIAL, doesn't compile, 7/1762 tests | same | MODULE_RELOCATION 3, UNKNOWN 2 | MODULE_RELOCATION 4, UNKNOWN 2 | US$2.69 | US$2.71 |
| jag-scss | GREEN, 44/44 tests | PARTIAL, 36/44 tests, 32 failing | worse | DEPENDENCY_VERSION 1, UNKNOWN 1 | SPRING_FRAMEWORK_7 1 | US$0.24 | US$2.43 |
| kfz | GREEN, 32/32 tests | GREEN, 32/32 tests | same |  |  | US$0.01 | US$0.01 |
| messaging-lib | PARTIAL, 38/46 tests, 1 failing | ENV_FAILURE | worse | JACKSON_3 5 |  | US$1.50 | US$0.02 |
| netzgrafik | PARTIAL, doesn't compile | PARTIAL, doesn't compile | same | MODULE_RELOCATION 2 | MODULE_RELOCATION 2 | US$0.21 | US$0.15 |
| octri-auth | GREEN, 88/88 tests | GREEN, 88/88 tests | same | MODULE_RELOCATION 2, JACKSON_3 1, SPRING_SECURITY_7 7 | MODULE_RELOCATION 2, JACKSON_3 1, SPRING_SECURITY_7 8 | US$1.02 | US$1.29 |
| oebs-fullmakt | GREEN, 42/42 tests | GREEN, 42/42 tests | same | JACKSON_3 1, UNKNOWN 3 | JACKSON_3 1, SPRING_FRAMEWORK_7 3 | US$0.27 | US$0.28 |
| pcss-criminal | PARTIAL, doesn't compile, 6/77 tests | PARTIAL, doesn't compile, 6/77 tests | same | UNKNOWN 1, SPRING_SECURITY_7 1 | SPRING_FRAMEWORK_7 1, SPRING_SECURITY_7 1 | US$0.37 | US$0.67 |
| petclinic-rest | PARTIAL, doesn't compile | GREEN, 216/216 tests | better | UNKNOWN 1 | BUILD_CONFIG 1, JACKSON_3 1, SPRING_FRAMEWORK_7 1 | US$0.52 | US$0.26 |
| promregator | BLOCKED, doesn't compile | PARTIAL, doesn't compile | same |  | SPRING_SECURITY_7 1, BUILD_CONFIG 1, MODULE_RELOCATION 1, UNKNOWN 5 | US$0.04 | US$1.11 |
| spring-addons | PARTIAL, doesn't compile | PARTIAL, 2/416 tests, 2 failing | better | SPRING_SECURITY_7 2 | MODULE_RELOCATION 1, SPRING_SECURITY_7 2 | US$0.43 | US$0.48 |
| spring-jwt | GREEN, 14/14 tests | GREEN, 14/14 tests | same | MODULE_RELOCATION 1 | MODULE_RELOCATION 1 | US$0.07 | US$0.07 |
| student-mgmt | PARTIAL, 122/122 tests, 3 failing | PARTIAL, 122/122 tests, 9 failing | same | JACKSON_3 1, SPRING_SECURITY_7 1 | SPRING_SECURITY_7 1 | US$0.34 | US$0.29 |
| swim-dispatch | GREEN, 39/39 tests | GREEN, 39/39 tests | same |  |  | US$0.02 | US$0.01 |

Change compares the end state: green, then compiling, then upgraded but not compiling, then not upgraded. Two runs that end the same way can still differ in what they fixed.

## Per app

| App | Size | Features | Recipe only | Recipe + Ferryman | Kept patches | Cost |
|---|---|---|---|---|---|---|
| banking-system | small | web, jpa, redis, flyway, validation, security | RED, doesn't compile | PARTIAL, 60/60 tests, 17 failing | JACKSON_3 1, UNKNOWN 1 | US$2.12 |
| basta | large | web, jpa, security, jackson | RED, doesn't compile | PARTIAL, doesn't compile | JACKSON_3 1, UNKNOWN 3, SPRING_FRAMEWORK_7 3 | US$0.63 |
| cron-validator | small | web, thymeleaf, amqp, quartz, actuator | RED, doesn't compile | GREEN, 91/91 tests | MODULE_RELOCATION 1 | US$0.08 |
| ebsconet | small | web, jpa, cache, validation, actuator | RED, doesn't compile | PARTIAL, doesn't compile | BUILD_CONFIG 1 | US$0.15 |
| efm-kosmos | medium | webflux, mail, validation | RED, doesn't compile | PARTIAL, 84/99 tests, 18 failing | MODULE_RELOCATION 1, DEPENDENCY_VERSION 1 | US$0.61 |
| emerald | small | web, jpa, redis, jdbc, validation, actuator, security | GREEN, 28/28 tests | GREEN, 28/28 tests |  | US$0.02 |
| hawkbit | large | web, jpa, hateoas, security, oauth2, validation, jackson | RED, doesn't compile | PARTIAL, doesn't compile, 7/1762 tests | MODULE_RELOCATION 4, UNKNOWN 2 | US$2.71 |
| jag-scss | medium | web, soap, actuator, security, jackson | RED, doesn't compile | PARTIAL, 36/44 tests, 32 failing | SPRING_FRAMEWORK_7 1 | US$2.43 |
| kfz | small | web | GREEN, 32/32 tests | GREEN, 32/32 tests |  | US$0.01 |
| messaging-lib | small | mail, jackson | RED, doesn't compile | ENV_FAILURE |  |  |
| netzgrafik | medium | web, jooq, security, oauth2-resource-server, actuator, flyway | RED, doesn't compile | PARTIAL, doesn't compile | MODULE_RELOCATION 2 | US$0.15 |
| octri-auth | medium | security, saml2, jpa, mustache, mail, validation, actuator | RED, doesn't compile | GREEN, 88/88 tests | MODULE_RELOCATION 2, JACKSON_3 1, SPRING_SECURITY_7 8 | US$1.29 |
| oebs-fullmakt | small | web, jpa, jackson, actuator | RED, doesn't compile | GREEN, 42/42 tests | JACKSON_3 1, SPRING_FRAMEWORK_7 3 | US$0.28 |
| pcss-criminal | medium | soap, security, jackson | RED, doesn't compile, 6/77 tests | PARTIAL, doesn't compile, 6/77 tests | SPRING_FRAMEWORK_7 1, SPRING_SECURITY_7 1 | US$0.67 |
| petclinic-rest | medium | web, jpa, jdbc, security, validation, cache, aop, actuator | RED, doesn't compile | GREEN, 216/216 tests | BUILD_CONFIG 1, JACKSON_3 1, SPRING_FRAMEWORK_7 1 | US$0.26 |
| promregator | medium | web, security, thymeleaf, actuator, cache | RED, doesn't compile | PARTIAL, doesn't compile | SPRING_SECURITY_7 1, BUILD_CONFIG 1, MODULE_RELOCATION 1, UNKNOWN 5 | US$1.11 |
| spring-addons | large | security, oauth2, web, webflux, jpa, thymeleaf, cache, aop, actuator | RED, doesn't compile | PARTIAL, 2/416 tests, 2 failing | MODULE_RELOCATION 1, SPRING_SECURITY_7 2 | US$0.48 |
| spring-jwt | small | web, security, jpa, validation | RED, doesn't compile | GREEN, 14/14 tests | MODULE_RELOCATION 1 | US$0.07 |
| student-mgmt | medium | web, jpa, validation, security | RED, doesn't compile | PARTIAL, 122/122 tests, 9 failing | SPRING_SECURITY_7 1 | US$0.29 |
| swim-dispatch | medium | web, jpa, mail, actuator, messaging, spring-cloud | GREEN, 39/39 tests | GREEN, 39/39 tests |  | US$0.01 |

## Failure classes seen

Error groups the fix loop classified in recipe + Ferryman mode, across all apps.

| Class | Error groups | Apps | Kept patches |
|---|---|---|---|
| UNKNOWN | 24 | 7 | 11 |
| MODULE_RELOCATION | 18 | 9 | 13 |
| SPRING_SECURITY_7 | 13 | 5 | 13 |
| BUILD_CONFIG | 12 | 5 | 3 |
| SPRING_FRAMEWORK_7 | 9 | 5 | 9 |
| JACKSON_3 | 7 | 6 | 5 |
| DEPENDENCY_VERSION | 6 | 2 | 1 |
| JACKSON2_ONLY_LIBRARY | 3 | 3 | 0 |

## Notes

- Kotlin support was added in v0.2, motivated by promregator and by Kotlin being common in Spring apps; it was
  checked only on a fixture before the heldout run.
- The comparison's earlier column is the 2026-12-03 run, made with Ferryman v0.1 (before results recorded a
  version).
- The five apps that were heldout in v0.1 (kfz, ebsconet, netzgrafik, swim-dispatch, hawkbit) are tuning apps in
  v0.2, and some v0.2 guidance came from what they showed in v0.1 (ebsconet: openapi-generator; netzgrafik:
  zjsonpatch; hawkbit: module moves). Their v0.1 → v0.2 change is not an unbiased measure; the v0.2 heldout set is.

- **banking-system** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST com.banking.security.JwtServiceTest#extractEmail_shouldReturnNullForNullToken: model says a person must decide: Boot 4 `@WebMvcTest` no longer auto-configures a cache, so `@EnableCaching` fails in every slice test, not just this one. Patching only this file (as attempt 6 did) leaves the othe...
  - Blocked: TEST com.banking.controller.UserControllerTest#register_shouldReturnCreated: no kept fix after 2 attempts
  - Blocked: TEST com.banking.controller.TransactionControllerTest#getTransactionById_shouldReturnOk: no kept fix after 2 attempts
  - Blocked: TEST com.banking.controller.AccountControllerTest#deposit_shouldReturnOk: model says a person must decide: Boot 4's `@WebMvcTest` no longer applies `@AutoConfigureCache`, so `@EnableCaching` fails in every slice test. Attempts 16 and 17 fixed this test, but User, Transaction and JwtService tests ...
- **basta** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE ValidationHelper.java:57: JACKSON2_ONLY_LIBRARY needs a person to decide: networknt json-schema-validator only accepts Jackson 2 types, so this call can't move to Jackson 3. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library ...
- **ebsconet** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: COMPILE ModEbsconetSpringConfiguration.java:12: JACKSON2_ONLY_LIBRARY needs a person to decide: The jackson-databind-nullable JsonNullableModule is a Jackson 2 Module and cannot convert to Jackson 3 JacksonModule.. Options: keep Jackson 2 for this call site: build the library's input with a Jacks...
- **efm-kosmos** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST WebClientJavaArchiveRepositoryTest.java:95: model says a person must decide: The correct fix is removing `<netty.version>` so Boot 4.2's BOM picks Netty 4.2 (attempt 6). That got past this error. The cucumber `NotAMockException` failures at `LauncherSteps.java:26` are most likely a separate ...
  - Blocked: TEST WebClientJavaArchiveRepository.java:78: model says a person must decide: Removing the `<netty.version>` pin (attempt 9) fixes this error, and it cannot be repeated. It exposes an unrelated `NotAMockException` at `LauncherSteps.java:26`, which I may not edit. Options: 1. Accept attempt 9 and ...
- **hawkbit** (recipe + Ferryman): PARTIAL, cost budget reached (US$2.632036 of US$3.00 spent)
  - Blocked: COMPILE DefaultTenantConfiguration.java:24: no kept fix after 4 attempts
  - Blocked: COMPILE DefaultTenantConfiguration.java:26: model says a person must decide: The classes now live in `org.springframework.boot.data.metrics`, in the `spring-boot-data-commons` module. No starter brings in only that module. Options: (a) Add `org.springframework.boot:spring-boot-data-commons` to `h...
- **jag-scss** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST FileControllerTests.java:32: model says a person must decide: The `log4j2.version=2.17.1` pin is too old for Spring Framework 7's commons-logging bridge. Removing it was rejected (needs build-edit permission). Bumping it to 2.25.3 caused ApplicationContext load failures in other tests. Optio...
  - Blocked: TEST FileControllerTests.java:32: model says a person must decide: Raising `log4j2.version` to 2.25.x fixes this error, as attempts 9 and 11 showed. It then exposes an ApplicationContext load failure whose root cause isn't shown. A person must provide that cause (full stack trace). Options: - Rem...
  - Blocked: TEST CourtController.java:180: model says a person must decide: Pinned log4j 2.17.1 breaks `LogManager` initialisation. Raising it to 2.24.3 or 2.25.3 (attempts 14–16) breaks Spring context loading instead. That suggests a logging-binding conflict, likely from splunk-library-javalogging. A versio...
  - Blocked: TEST ca.bc.gov.open.scss.CommonTests#initializationError: model says a person must decide: The `log4j2.version=2.17.1` override causes this error. Bumping it (attempts 19 and 21) cleared it but exposed an unrelated ApplicationContext failure. The error report does not show the cause of that failu...
  - Blocked: OTHER : no kept fix after 4 attempts
- **messaging-lib** (recipe + Ferryman): ENV_FAILURE, ModelException: Model call failed: Request failed
- **netzgrafik** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE JsonHandler.java:81: JACKSON2_ONLY_LIBRARY needs a person to decide: zjsonpatch only accepts Jackson 2 types, so this call can't move to Jackson 3. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) ...
- **pcss-criminal** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: OTHER : model says a person must decide: The JAXB plugin and `demsCase.xsd` live in `pcss-criminal-model`, and I may edit neither; the root pom has no JAXB plugin. Line 8 col 95 is probably the old `java.sun.com/xml/ns/jaxb` binding namespace or version, which newer JAXB plugins reject. Options: ...
  - Blocked: OTHER : model says a person must decide: The parse error comes from the JAXB plugin in `pcss-criminal-model/pom.xml`, which I can't edit or see. The root `pom.xml` has no JAXB plugin, and `pcss-2.xsd` line 45 isn't visible. Options: - (a) Provide `pcss-criminal-model/pom.xml` so its JAXB plugin `...
  - Blocked: OTHER : model says a person must decide: The JAXB schema parse fails in `pcss-criminal-model`, whose `pom.xml` declares the JAXB plugin and is not editable here. The root `pom.xml` has no related setting. Options: - Allow editing `pcss-criminal-model/pom.xml` to raise the JAXB plugin `<version>` ...
  - Blocked: OTHER : no project file to edit for this error (some files need --allow-build-edits)
  - Blocked: OTHER : model says a person must decide: The schema parsing fails in the `pcss-criminal-secure-model` JAXB plugin (`pcss-secure-2.xsd`, line 13, column 83). That plugin is configured in `pcss-criminal-secure-model/pom.xml`, which I can't edit and can't see. Options: - Make that module pom editabl...
  - Blocked: OTHER : model says a person must decide: The JAXB/XJC failure comes from the `pcss-criminal-secure-model` module, but only the parent pom.xml is editable. Its JAXB plugin and the XSD are not visible, so the cause of the error at line 15, column 46 can't be confirmed. Options: - Allow editing `pcs...
  - Blocked: OTHER : model says a person must decide: The JAXB schema error comes from `pcss-criminal-secure-model`, but its `pom.xml` (the JAXB plugin configuration) is not provided or editable. The root pom has no JAXB plugin. Options: - Supply that module's pom so its JAXB plugin `<version>` can be raised....
  - Blocked: OTHER : model says a person must decide: The JAXB schema-parse failure comes from `pcss-criminal-secure-model/pom.xml` (or `pcss-secure-3.xsd` line 70), and I can't edit or see either file; the root pom has no JAXB plugin. Options: - Make that module pom editable so I can raise its JAXB plugin ve...
  - Blocked: COMPILE MainPortHealthControllerTest.java:25: model says a person must decide: In Boot 4, `HealthEndpoint.health()` returns `HealthDescriptor`, not `Health`. Fixing the stubs needs new setup code, such as mocked descriptors, which goes beyond import, type and annotation changes. The earlier attem...
- **promregator** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE OAuth2XSUAAEnricher.java:44: model says a person must decide: SAP token-client's `HttpClientFactory` and `DefaultOAuth2TokenService` still use Apache HttpClient 4. That library is no longer on the classpath, and pom edits are not allowed here. Options: 1. Add `org.apache.httpcomponents:ht...
  - Blocked: COMPILE OAuth2XSUAAEnricher.java:45: model says a person must decide: The SAP security library's `HttpClientFactory` and `DefaultOAuth2TokenService` apparently disagree on Apache HttpClient generations (4 vs 5). I can't confirm a valid constructor or replacement without the library's API. Options...
  - Blocked: COMPILE PromregatorHttpClientFactory.java:22: model says a person must decide: SAP `HttpClientFactory.createClient(ClientIdentity)` expects a return type this classpath cannot satisfy. Apache HttpClient 4 (`org.apache.http`) is missing, and pom edits are not allowed here. A person must choose one...
  - Blocked: COMPILE PromregatorHttpClientFactory.java:34: model says a person must decide: The SAP `token-client` `HttpClientFactory` interface expects a different `CloseableHttpClient` type. The HttpClient 4 (`org.apache.http`) classes are not on the classpath, and pom edits are not allowed here. A person m...
  - Blocked: COMPILE PromregatorHttpClientFactory.java:33: model says a person must decide: The SAP `HttpClientFactory` on the classpath no longer declares `createClient(ClientIdentity)`. The class still uses Apache HttpClient 5 types. I can't see the library's new API. Removing `@Override` would compile, but...
- **spring-addons** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: COMPILE SerializationHelper.java:17: model says a person must decide: Boot's `HttpMessageConverters` moved to `org.springframework.boot.http.converter.autoconfigure`, was deprecated in 4.0, and appears gone in 4.2. Replacing it changes the public constructor and its callers. Options: 1. Use Frame...
  - Blocked: TEST ClasspathClaimsTest.java:52: model says a person must decide: Spring Security 7 adds a third authority to the mocked `JwtAuthenticationToken`, most likely a MFA factor authority such as `FACTOR_BEARER`. Fixing this means changing the asserted count, which changes what the test checks, or cha...
- **student-mgmt** (recipe + Ferryman): PARTIAL, every remaining error is blocked or reported
  - Blocked: TEST StudentControllerTest.java:167: model says a person must decide: The fix belongs in app-wide mapper config, but no config class or application properties are editable, and a controller/filter bean is forbidden. Options: 1. Add a `JsonMapperBuilderCustomizer` bean calling `builder.disable(Enu...
  - Blocked: TEST StudentControllerTest.java:360: model says a person must decide: The fix belongs in an app-wide `JsonMapperBuilderCustomizer`, and no Jackson config class is editable. Jackson 3 writes `HttpStatus` with `toString()`. Options: 1. Allow creating or editing a config class (e.g. `JacksonConfig`)...

Tests left out because the sandbox can't run them (they need Docker or a database):

- banking-system: `BankingSystemApplicationTests`
- basta: `DatabaseScriptsTest`
- student-mgmt: `StudentManagementSystemApplicationTests`

Recipe-only runs end RED whenever the upgraded app doesn't compile or tests fail: that is what the fix loop is for, so they aren't listed one by one. Each app's `run.json`, report and logs are in its results folder.
