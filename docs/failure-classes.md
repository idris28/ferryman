# Failure classes

What can still be broken after the OpenRewrite Spring Boot 4 recipe has run, and how
Ferryman handles each kind. The classifier, the fix prompt and the report all read
this file, so keep the class names (`UPPER_SNAKE`) stable.

**Evidence** says where we know a class from:
- *seen*: hit in a real run (see `manual-run-01.md`, `upstream-petclinic-boot4.diff`, and
  UpgradeBench: `bench/results/2026-12-03`, summarised in
  [Seen in UpgradeBench 2026-12-03](#seen-in-upgradebench-2026-12-03))
- *expected*: from migration guides; not yet seen in our own runs. Treat the guidance
  as a starting point and correct it when a real run disagrees.

## Summary

| Class | Fixed by | pom.xml edits | Test-file edits | Evidence |
| --- | --- | --- | --- | --- |
| `ENVIRONMENT` | Nobody: report only | No | No | seen (petclinic errors 0 and 2; bench: 3 tests need Docker or a database) |
| `FORMATTING` | Project formatter, no AI | No | Yes (formatter only) | seen (petclinic error 1; bench: spotless in 3 apps) |
| `MODULE_RELOCATION` | Mapping table first, AI fallback | Yes: add the matching starter | Yes: imports only | seen (upstream diff, 7 moves; bench: 19 groups, 8 apps, 10 kept) |
| `JACKSON_3` | AI with guidance | Yes: remove `spring-boot-jackson2` once unused | Yes: imports and types only | seen (jackson3 fixture; bench: 19 groups, 7 apps, 11 kept) |
| `SPRING_SECURITY_7` | AI with guidance | No | Yes: imports only | seen (security7 fixture; bench: 11 groups, 4 apps, 11 kept) |
| `SPRING_FRAMEWORK_7` | AI with guidance | No | Yes: imports and types only | seen (bench: basta, oebs-fullmakt, petclinic-rest; `spring-framework7` fixture) |
| `TEST_SUPPORT` | Mapping first, AI fallback | Yes: test-scope starters | Yes: imports and annotations only | seen once (bench: 1 group, 0 kept) |
| `PROPERTY_RENAMED` | Mapping first, AI fallback | No | No | expected (not seen in bench) |
| `DEPENDENCY_VERSION` | AI with guidance | Yes: versions only | No | seen (bench: 5 groups, 3 apps, 2 kept) |
| `BUILD_CONFIG` | AI with guidance | Yes: known build settings only (openapi-generator `useJakartaEe`/`useSpringBoot3` set to true; remove a version pin the Spring Boot BOM manages; Kotlin or JAXB plugin version; split a combined kotlin-maven-plugin `<arg>`) | No | seen (bench: ebsconet, petclinic-rest, efm-kosmos, basta; `build-config` fixture) |
| `JACKSON2_ONLY_LIBRARY` | Human decision: `BLOCKED` (found by Ferryman, no model call) | No | No | seen (bench: messaging-lib, netzgrafik, basta; `jackson2-library` fixture) |
| `UNSUPPORTED_COMPONENT` | Human decision: `BLOCKED` | No | No | expected (not seen in bench) |
| `UNKNOWN` | AI, then `BLOCKED` if it fails | No | No | seen (bench: 48 groups, 9 apps, 15 kept) |

Rules that apply to every class:
- Never delete, disable (`@Disabled`) or weaken a test to make it pass.
- Import changes and type renames in test files are allowed; changes to what a test
  asserts are not.
- Run the project formatter after every kept patch (see `FORMATTING`).

---

## ENVIRONMENT

The build failed for a reason outside the code. Ferryman must never patch code for these.

**Signals**
- Recipe or build tries to download something and fails: `Failed to download`,
  `Could not transfer artifact`, `Connection refused`, `UnknownHostException`
- Ports and external services: `Address already in use`, `role "..." does not exist`,
  `Connection to localhost:5432 refused`, `Could not find a valid Docker environment`
- The same test also fails on the **baseline** run (pre-upgrade). This is the strongest signal.

**Handling**
- Mark the error `ENVIRONMENT` and report it; do not send it to the fix agent.
- Recipe stage: exclude Gradle files for Maven-only projects
  (`-Drewrite.exclusions=**/*.gradle,**/gradle/**,gradlew,gradlew.bat`).
- Tests that need Docker Compose or Testcontainers run inside the sandbox, where no local
  database can answer on the same port.

**Seen**: petclinic error 0 (recipe tried to download `gradle-8.14.8-bin.zip`) and
error 2 (local Postgres on 5432 answered instead of the Compose container).

---

## FORMATTING

The recipe or a patch changed code layout (usually import order) and the project's
formatter check fails. Maven stops here **before** compiling, so real compile errors
stay hidden until this passes.

**Signals**
- `spring-javaformat ... validate ... Formatting violations found`
- `spotless:check ... The following files had format violations`
- Checkstyle import-order rules (`ImportOrder`, `CustomImportOrder`)

**Handling (no AI)**
- Detect the formatter from the pom: `spring-javaformat-maven-plugin` →
  `mvn spring-javaformat:apply`; `spotless-maven-plugin` → `mvn spotless:apply`.
- Run it after the recipe stage (commit as "Stage 1b: project formatter") and again
  after every kept patch, before the rebuild.
- Checkstyle has no auto-fix: send the error to the fix agent with the rule name.

**Seen**: petclinic error 1, `CrashControllerIntegrationTests.java` after the recipe
rewrote its imports.

---

## MODULE_RELOCATION

Spring Boot 4 split the large `spring-boot-autoconfigure` jar into one module per
technology. Many classes moved package, and some need a new starter on the classpath.
Fixing the import alone is not enough when the class now lives in a module the project
doesn't depend on yet.

**Signals**
- `package org.springframework.boot.<...> does not exist`
- `cannot find symbol` where the symbol is a Spring Boot class
- After the import is fixed: still `package ... does not exist` → the starter is missing

**Handling**
1. Look the old class up in the mapping table below (and `mappings/module-relocations.yaml`
   once it exists). If found: rewrite the import and add the starter if listed. No AI.
2. If not found: send to the fix agent with this guidance. Allow it to add one
   `spring-boot-starter-*` dependency (no version: the parent manages it).
3. Add every new mapping the AI finds to the table after a human checks it.

**Mapping table**

These come from the maintainers' petclinic upgrade, made on **4.0.0-M2**. Check each one
against the 4.2 API docs; names changed between milestones and GA.

| Old class (Boot 3) | New class (Boot 4) | Starter to add |
| --- | --- | --- |
| `org.springframework.boot.autoconfigure.cache.JCacheManagerCustomizer` | `org.springframework.boot.cache.autoconfigure.JCacheManagerCustomizer` | — |
| `org.springframework.boot.web.client.RestTemplateBuilder` | `org.springframework.boot.restclient.RestTemplateBuilder` | `spring-boot-starter-restclient` |
| `org.springframework.boot.test.web.server.LocalServerPort` | `org.springframework.boot.web.server.test.LocalServerPort` | — |
| `org.springframework.boot.test.web.client.TestRestTemplate` | `org.springframework.boot.web.server.test.client.TestRestTemplate` | see `TEST_SUPPORT` |
| `org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration` | `org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration` | — |
| `org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration` | `org.springframework.boot.jdbc.autoconfigure.DataSourceTransactionManagerAutoConfiguration` | — |
| `org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration` | `org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration` | — |

**Seen**: all 7 in `upstream-petclinic-boot4.diff`. In our own run the recipe already
fixed all of them, so expect this class mainly in code the recipe can't parse or in
classes it has no rule for.

---

## JACKSON_3

Spring Boot 4 uses Jackson 3. The recipe (rewrite-spring 6.37.1) migrates most Jackson 2
code itself: `com.fasterxml.jackson.core`/`.databind` imports move to `tools.jackson`,
`JsonSerializer` becomes `ValueSerializer`, `JsonProcessingException` becomes
`JacksonException`. It does **not** add the `spring-boot-jackson2` compatibility module,
and it leaves Spring Boot's Jackson 2 integration classes such as
`Jackson2ObjectMapperBuilderCustomizer` alone, so the build is red after the recipe.
Ferryman's goal is the full move. If a project already has the `spring-boot-jackson2`
shim, remove it once no Jackson 2 code is left.

**Signals**
- `package org.springframework.boot.autoconfigure.jackson does not exist`
- `cannot find symbol: class Jackson2ObjectMapperBuilderCustomizer`
- `package com.fasterxml.jackson.databind does not exist`,
  `package com.fasterxml.jackson.core does not exist` (code the recipe didn't rewrite,
  or after removing the shim)
- Context failures: `No qualifying bean of type 'com.fasterxml.jackson.databind.ObjectMapper'`
- Tests that compare JSON output fail because a Jackson 3 default changed

**Guidance for the fix agent**
- Packages: `com.fasterxml.jackson.core` → `tools.jackson.core`,
  `com.fasterxml.jackson.databind` → `tools.jackson.databind`.
  **Annotations do not move**: keep `com.fasterxml.jackson.annotation.*`.
- `Jackson2ObjectMapperBuilderCustomizer` → `JsonMapperBuilderCustomizer`
  (builder methods differ; use `builder.enable(...)`, `builder.disable(...)`,
  `builder.changeDefaultPropertyInclusion(...)`).
- Prefer `JsonMapper` over `ObjectMapper` when injecting. Mappers are immutable: no
  `configure(...)` or `registerModule(...)` on an existing mapper; use the builder or
  `mapper.rebuild()`.
- `JsonSerializer<T>` → `ValueSerializer<T>`, `JsonDeserializer<T>` → `ValueDeserializer<T>`,
  `SerializerProvider` → `SerializationContext`, `DeserializationContext` keeps its name.
- `JsonProcessingException` → `JacksonException`, which is unchecked. A `catch` for it can
  stay; `throws IOException` on serializer methods should go.
- `Module` beans → `JacksonModule` (for example `SimpleModule` from `tools.jackson.databind.module`).
- `@JsonComponent` → `@JacksonComponent`.
- If a test fails only because a default changed (for example property order), restore
  the old behaviour in the mapper config. Never change what the test expects.
- The app's own mapper configuration (classes with a `JsonMapperBuilderCustomizer`, a Jackson component, or a
  mapper or module `@Bean`) is offered for editing, and its `spring.jackson` settings are shown read-only. Restore
  a changed default there, so it applies app-wide: one `JsonMapperBuilderCustomizer` bean in the existing config
  class, not a bean in a controller. If the app has no such class, a new `JacksonConfig.java` in the application's
  package is offered: create it (a diff from `/dev/null`) with that one bean. Example: Jackson 3 writes enums with
  `toString()` (`HttpStatus` becomes
  `"404 NOT_FOUND"`); `builder.disable(EnumFeature.WRITE_ENUMS_USING_TO_STRING)` (`tools.jackson.databind.cfg`)
  brings names back.
- When no `com.fasterxml.jackson.core` or `.databind` imports remain, remove the
  `spring-boot-jackson2` dependency and rebuild.

**Evidence**: seen in the `jackson3` fixture (first Docker run, recipe 6.37.1, Boot 4.2.0):
the recipe migrated `MoneySerializer` and `OrderJsonService` and the `SimpleModule` import,
and left two compile errors in `JacksonConfig` (the missing
`org.springframework.boot.autoconfigure.jackson` package and
`Jackson2ObjectMapperBuilderCustomizer`). The guidance above is still from Spring's
Jackson 3 announcement; check it against the Boot 4.2 API docs. Fixture:
`src/test/projects/jackson3`. In the 2026-12-03 bench, student-mgmt's enum fix went into one controller and left a
second test class failing; the `jackson3-config` fixture repeats that case (2 tests expect `NOT_FOUND`, get
`404 NOT_FOUND`), and the customizer in its existing `JacksonConfig` makes all 5 tests pass
(`maven-output/jackson3-config-*.txt`).

---

## SPRING_SECURITY_7

Spring Boot 4 uses Spring Security 7, which removes APIs deprecated in 6.x. The recipe
(rewrite-spring 6.37.1, "Migrate to Spring Security 7.0") already turns the non-lambda DSL
and `.and()` chains into the lambda DSL, and renames `AuthorizationManager.check(...)` to
`authorize(...)`. It leaves `AntPathRequestMatcher`, the `DaoAuthenticationProvider`
constructor, and the `authorize` parameter type alone, so the build is red after the recipe.

**Signals**
- `cannot find symbol: class AntPathRequestMatcher` (also `variable AntPathRequestMatcher`
  for `AntPathRequestMatcher.antMatcher(...)`), location `org.springframework.security.web.util.matcher`
- `constructor DaoAuthenticationProvider ... cannot be applied to given types`
  (`required: ...UserDetailsService`, `found: no arguments`)
- `cannot find symbol: method setUserDetailsService(...)` on a `DaoAuthenticationProvider`
- `... is not abstract and does not override abstract method authorize(java.util.function.Supplier<? extends ...Authentication>, ...)`
  together with `method does not override or implement a method from a supertype`
- Not yet seen, because the recipe fixes them: `cannot find symbol: method and()`,
  `authorizeRequests`, `antMatchers` / `mvcMatchers`, `WebSecurityConfigurerAdapter`

**Guidance for the fix agent**
- `new AntPathRequestMatcher("/x")` and `AntPathRequestMatcher.antMatcher("/x")` →
  `PathPatternRequestMatcher.withDefaults().matcher("/x")`
  (`org.springframework.security.web.servlet.util.matcher`). Keep every pattern; a
  `"/admin"` plus `"/admin/**"` pair stays a pair.
- `new DaoAuthenticationProvider()` + `setUserDetailsService(users)` →
  `new DaoAuthenticationProvider(users)`; keep `setPasswordEncoder(...)`.
- A custom `AuthorizationManager<T>` must implement
  `authorize(Supplier<? extends Authentication>, T)`. Change the parameter type only;
  the decision logic stays the same.
- If the recipe didn't run on a class: use the lambda DSL
  (`http.authorizeHttpRequests(auth -> auth.requestMatchers(...).permitAll())`), replace
  `.and()` chains with separate lambda calls on `http`, and replace
  `WebSecurityConfigurerAdapter` with a `SecurityFilterChain` `@Bean`.
- Keep the same rules in the same order. Security changes must not widen access; if
  unsure, reply `BLOCKED` and explain.

**Evidence**: seen in the `security7` fixture (recipe 6.37.1, Boot 4.2.0). The recipe left
9 compile errors: 5 for `AntPathRequestMatcher`, 2 for `DaoAuthenticationProvider`, 2 for
`authorize`. The live fix loop (Claude Opus 5.5, `Security7LiveTest`) classified all three
groups as this class and fixed each on the first attempt with the changes above: 6 model
calls, US$0.13, build green. The 3 `SecurityRulesTest` assertions were unchanged, and a
separate access check the model never saw passed: `/public` 200, `/account` 401, `/admin`
403 for a USER. Fixture: `src/test/projects/security7`.

---

## SPRING_FRAMEWORK_7

Spring Boot 4 uses Spring Framework 7, which removes APIs deprecated in 6.x. The recipe (rewrite-spring 6.37.1)
leaves these alone. These are Framework classes (`org.springframework.*` outside `org.springframework.boot`), so
they are not `MODULE_RELOCATION`; Spring Security ones are `SPRING_SECURITY_7`.

**Signals**
- `package org.springframework.orm.hibernate5 does not exist` (also `orm.hibernate5.support`)
- `cannot find symbol: method setUseTrailingSlashMatch(boolean)` on a `PathMatchConfigurer`
- `constructor ContentCachingRequestWrapper in class ContentCachingRequestWrapper cannot be applied to given types`
- `cannot find symbol: method entrySet()` (or another `Map` method) on an `HttpHeaders`: it is no longer a
  `MultiValueMap`
- Any other `cannot find symbol` or changed signature for an `org.springframework` class that is not Spring Boot or
  Spring Security

**Guidance for the fix agent**
- `org.springframework.orm.hibernate5.HibernateExceptionTranslator` →
  `org.springframework.orm.jpa.hibernate.HibernateExceptionTranslator`. An import used only in Javadoc: point the
  Javadoc at the JPA class (`OpenEntityManagerInViewFilter` for `OpenSessionInViewFilter`). Code built on
  Hibernate's native `SessionFactory` support (`LocalSessionFactoryBean`, `HibernateTransactionManager`): reply
  `BLOCKED`, moving it to JPA is a person's decision.
- `setUseTrailingSlashMatch(true)`: remove the call and register
  `UrlHandlerFilter.trailingSlashHandler("/**").wrapRequest().build()` (`org.springframework.web.filter`) as a
  `@Bean`, so `/items/` still reaches `/items`. With Spring Security, make it run before the security filters
  (a `FilterRegistrationBean` with `Ordered.HIGHEST_PRECEDENCE`), so access rules see the same path.
- `new ContentCachingRequestWrapper(request)` → `new ContentCachingRequestWrapper(request, Integer.MAX_VALUE)`, which
  keeps the old unlimited caching (or the limit the code already uses elsewhere).
- `HttpHeaders` is not a `Map` any more: `entrySet()` → `headerSet()`.
- Keep the behaviour: the same paths match, the same bodies are cached, the same headers are read. Never change a
  test's assertions.

**Evidence**: seen in the 2026-12-03 bench as `UNKNOWN`: basta (`orm.hibernate5`, `setUseTrailingSlashMatch`),
oebs-fullmakt (`ContentCachingRequestWrapper`, `HttpHeaders.entrySet()`; green after the fixes),
petclinic-rest (`orm.hibernate5.support` in Javadoc). Fixture: `src/test/projects/spring-framework7`: the recipe
leaves all four (`maven-output/spring-framework7-after-recipe.txt`, 6 errors); the changes above make it green
with its 5 tests unchanged, trailing-slash matching included (`spring-framework7-fixed.txt`).

---

## TEST_SUPPORT

Test infrastructure moved or changed.

**Signals**
- `cannot find symbol: class MockBean` / `SpyBean`
- `TestRestTemplate` or `WebTestClient` beans missing in `@SpringBootTest` tests
- Testcontainers 2 package or artifact changes (`org.testcontainers.containers.*`)

**Guidance**
- `@MockBean` → `@MockitoBean`, `@SpyBean` → `@MockitoSpyBean`
  (`org.springframework.test.context.bean.override.mockito`).
- `TestRestTemplate` and similar test clients may need a test-scope starter and an
  `@AutoConfigure...` annotation in Boot 4. Check the Boot 4 migration guide for the
  exact names.
- Imports and annotations only. Never change assertions.

**Evidence**: expected. The recipe includes `@MockBean` replacement and
"Migrate to testcontainers-java 2.x".

---

## PROPERTY_RENAMED

Configuration keys in `application.properties` / `application.yml` were renamed or removed.

**Signals**
- Startup warnings, or tests failing because a setting no longer takes effect
- Context failures naming a property

**Handling**
- Add `spring-boot-properties-migrator` (runtime scope) for one test run; it reports every
  renamed or removed key at startup. Apply the renames, then remove the migrator.
- Never change a property's value, only its key.

**Evidence**: expected. The recipe includes "Migrate Spring Boot properties to 4.0".

---

## DEPENDENCY_VERSION

A dependency is no longer managed by the Spring Boot 4 BOM, or a third-party library
needs a Boot 4 compatible version.

**Signals**
- `'dependencies.dependency.version' for ... is missing`
- `Could not find artifact ...` for a version that no longer exists
- `NoSuchMethodError` / `ClassNotFoundException` at test time from a third-party library

**Guidance**
- Prefer removing a pinned version so the BOM manages it.
- For third-party libraries (springdoc, mapstruct, etc.) move to the release line that
  states Spring Boot 4 support. Change versions only.

**Evidence**: expected; parser samples `dependency-not-found.txt` and
`dependency-unmanaged-version.txt`.

---

## BUILD_CONFIG

The code is fine, but the build is set up for Spring Boot 3: a code generator writes old code, or the project pins
a version that Boot 4.2 needs newer. The fix is a small change to `pom.xml` build settings, never to generated
code (anything under `target/` is overwritten on the next build and may not be edited).

**Signals**
- Compile errors in files under `target/generated-sources` (openapi-generator output):
  `package javax.validation does not exist`, `package javax.annotation does not exist`,
  `package javax.servlet.http does not exist`, `cannot find symbol` for `Valid`, `NotNull`, `Size`, `Generated`
- Test-time `NoSuchMethodError` or `NoClassDefFoundError` from a library whose version the project pins with a
  property the Spring Boot BOM also defines, e.g. `junit-jupiter.version` (JUnit 5 with Spring Framework 7:
  `ExtensionContext$Store.computeIfAbsent`) or `netty.version` (Netty 4.1 with Reactor Netty:
  `io/netty/channel/MultiThreadIoEventLoopGroup`)
- A Kotlin or JAXB code-generation plugin fails because its version is too old for Boot 4.2
- kotlin-maven-plugin rejects its arguments, e.g. `Unknown -Xjsr305 mode: strict -Xopt-in=kotlin.RequiresOptIn`:
  two flags in one `<arg>`, which the Kotlin version Boot 3.5 managed accepted and Kotlin 2.4 doesn't

**Guidance for the fix agent**
- openapi-generator: the recipe replaces `useSpringBoot3` with `useSpringBoot4` and `useJackson3`, which
  openapi-generator 7.16.0 ignores, so it falls back to `javax`. Add `<useJakartaEe>true</useJakartaEe>` to that
  execution's `<configOptions>`; change nothing else in the plugin.
- A pinned version the BOM manages: remove the property (for example `<junit-jupiter.version>`) or the
  dependency's `<version>`, so Spring Boot 4.2's BOM decides. Don't set a different number instead.
- Kotlin: remove the `kotlin.version` pin if the BOM manages it, otherwise raise it. JAXB: raise the plugin's
  `<version>`.
- Kotlin compiler arguments: split a combined `<arg>` into one `<arg>` per flag, with the same flags in the same
  order. Don't rename, add or drop a flag (that needs `--allow-build-edits`).
- Anything else in the build (compiler arguments, other plugins, profiles, a different generator): reply
  `BLOCKED` and name the exact change that needs `--allow-build-edits`.

**Evidence**: seen in the 2026-12-03 bench as `UNKNOWN` and `DEPENDENCY_VERSION` (ebsconet and petclinic-rest
generated `javax` code; efm-kosmos pinned `netty.version`; basta pinned `junit-jupiter.version`). Fixture:
`src/test/projects/build-config` (openapi-generator 7.16.0 plus a pinned `junit-jupiter.version`); in the sandbox,
`useJakartaEe` and removing the pin make it green (`maven-output/build-config-*.txt`). promregator (2026-12-03
bench, `UNKNOWN`): Kotlin 2.4.21 rejects its combined `<arg>`; splitting it gets past the Kotlin compile
(`maven-output/promregator-kotlin-args*.txt`).

---

## JACKSON2_ONLY_LIBRARY

The recipe moves every `ObjectMapper` and `JsonNode` to Jackson 3 (`tools.jackson`), including values the code
passes to a library whose API only takes Jackson 2 types (`com.fasterxml.jackson.databind`). That call can't move
to Jackson 3 until the library does, so a person has to choose how to bridge it.

**Signals**
- `incompatible types: tools.jackson.databind.JsonNode cannot be converted to com.fasterxml.jackson.databind.JsonNode`
  at a call into a library
- `no suitable method found for fromJson(String,tools.jackson.databind.ObjectMapper)` or
  `no suitable method found for validate(tools.jackson.databind.JsonNode)`: a library method that takes a
  Jackson 2 type
- At test time, a library's own Jackson 2 mapper fails because Boot 4 no longer brings a Jackson 2 module, e.g.
  `Java 8 date/time type java.time.ZonedDateTime not supported by default` from `com.twilio`
- Known libraries: Twilio SDK (`com.twilio`), zjsonpatch (`com.flipkart.zjsonpatch`), networknt
  json-schema-validator (`com.networknt.schema`)

**Handling**: always `BLOCKED`. For the known libraries Ferryman finds the compile errors itself (a Jackson 2/3
mismatch in a file that imports one, see `src/main/resources/jackson2-only-libraries.txt`) and spends no model
call. The report lists the options.

**Options**
- keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings
  Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string
- move to a release of the library that supports Jackson 3, if there is one
- replace the library

**Evidence**: seen in the 2026-12-03 bench (messaging-lib with Twilio, netzgrafik with zjsonpatch, basta with
networknt json-schema), where the fix loop spent up to 4 attempts per error. Fixture:
`src/test/projects/jackson2-library` (zjsonpatch 0.4.16): the recipe leaves the `incompatible types` error above
(`maven-output/jackson2-library-after-recipe.txt`); keeping Jackson 2 for the one call makes it green
(`jackson2-library-kept-jackson2.txt`).

---

## UNSUPPORTED_COMPONENT

Something the app uses has no Spring Boot 4 equivalent, so a person must choose.

**Signals**
- Undertow (`spring-boot-starter-undertow`): not supported in Boot 4
- Any removed integration with no replacement in the mapping table

**Handling**: always `BLOCKED`. The report lists the options (for Undertow: Tomcat or
Jetty) and the files involved. Ferryman never picks silently.

---

## UNKNOWN

Nothing above matched. The classifier must answer `UNKNOWN` rather than guess.
The fix agent gets the error without class guidance and a smaller attempt budget. If it
fails, the error is `BLOCKED` and goes into the report as a candidate for a new class.

---

## Seen in UpgradeBench 2026-12-03

Evidence from the first UpgradeBench run: 20 apps, Spring Boot 3.5 → 4.2.0, recipe
rewrite-spring 6.37.1, fix loop with Claude Opus 5.5. Each app's `attempts.jsonl`, report and logs are in
`bench/results/2026-12-03/<app>/full/`. Apps marked *(heldout)* are in the heldout group.

**This section is not sent to the model.** `FailureClasses` reads only the summary table and the
`## CLASS_NAME` sections, so nothing below changes the classifier or the fix prompt yet. Moving
any of it into a class section changes the prompts. Moving anything learned from a heldout app
also means those apps can no longer be heldout in a later run.

"Kept" means the targeted error was gone and no new error appeared. "Green" means the app's
whole build passed afterwards, which is the stronger check.

### By class

**`MODULE_RELOCATION`**: 19 groups in 8 apps, 10 patches kept. New moves, each used by a kept patch:

| Old (Boot 3) | New (Boot 4) | Starter | Checked by |
| --- | --- | --- | --- |
| `org.springframework.boot.web.servlet.error.ErrorAttributes`, `DefaultErrorAttributes` | `org.springframework.boot.webmvc.error.*` | none (webmvc starter already there) | green: spring-jwt; kept: octri-auth |
| `org.springframework.boot.env.EnvironmentPostProcessor` | `org.springframework.boot.EnvironmentPostProcessor` | none | kept: efm-kosmos |
| `org.springframework.boot.autoconfigure.mustache.MustacheProperties` | `org.springframework.boot.mustache.autoconfigure.MustacheProperties` | `spring-boot-starter-mustache` | kept, app later green: octri-auth |
| `org.springframework.boot.autoconfigure.jooq.DefaultConfigurationCustomizer` | `org.springframework.boot.jooq.autoconfigure.DefaultConfigurationCustomizer` | none (jooq starter already there) | kept: netzgrafik *(heldout)* |
| `org.springframework.boot.actuate.autoconfigure.observation.web.servlet.WebMvcObservationAutoConfiguration` | `org.springframework.boot.webmvc.autoconfigure.WebMvcObservationAutoConfiguration` | `spring-boot-starter-webmvc` | kept: hawkbit *(heldout)* |
| `org.springframework.amqp.rabbit.*` (no longer from the amqp starter) | unchanged | `spring-boot-starter-rabbitmq` | green: cron-validator |
| Flyway auto-config, `org.springframework.boot.security.autoconfigure.*` (import already right, module missing) | unchanged | `spring-boot-starter-flyway` (test scope), `spring-boot-starter-security` | kept: hawkbit *(heldout)* |

- New signal: the recipe often fixes the import but not the dependency, so the build says
  `package org.springframework.boot.<tech>.autoconfigure does not exist` for an import that is
  already correct. The fix is the starter, not the import (hawkbit, 2 cases).
- In netzgrafik *(heldout)* the import was only used to exclude R2DBC auto-config. The kept fix
  dropped the exclusion because the R2DBC module is no longer on the classpath; adding the starter
  would have turned R2DBC back on.
- Not solved: `HttpMessageConverters` (spring-addons; the model believes it was deprecated in 4.0
  and removed in 4.2) and `ObservationProperties` / `RepositoryTagsProvider` (hawkbit *(heldout)*,
  no kept fix before the app's budget ran out). Both need the 4.2 API docs, not memory.

**`JACKSON_3`**: 19 groups in 7 apps, 11 patches kept.
- Confirmed: `Jackson2ObjectMapperBuilderCustomizer` →
  `org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer` (oebs-fullmakt, green).
- New: `GenericJackson2JsonRedisSerializer` → `GenericJacksonJsonRedisSerializer`, and
  `DefaultTyping` is a top-level type configured on the builder (banking-system).
- New: `MappingJackson2HttpMessageConverter.getObjectMapper()` returns a Jackson 2 mapper; inject
  Boot's Jackson 3 `JsonMapper` instead (octri-auth, green).
- New: Jackson 3 `ObjectMapper` has no `getFactory()` or `getDeserializationContext()`; use
  `createParser(...)` and the parser's `objectReadContext()` (messaging-lib).
- New, and the main reason apps stop: **third-party libraries still on Jackson 2**. The recipe
  rewrites every `ObjectMapper`/`JsonNode` import, including values passed to a library that
  only takes Jackson 2 types: Twilio `Message.fromJson` (messaging-lib), zjsonpatch `JsonDiff`
  (netzgrafik *(heldout)*), networknt json-schema (basta). Restoring the Jackson 2 import for
  that call site was kept twice; passing a JSON string instead was kept once. Twilio also needs
  Jackson 2's `jackson-datatype-jsr310`, which Boot 4 no longer brings in: blocked, needs a pom edit.
- New: a Jackson 3 default changed what tests see. Enums are written with `toString()`, so
  `HttpStatus` becomes `"404 NOT_FOUND"` (student-mgmt). The kept patch added a
  `JsonMapperBuilderCustomizer` bean in a controller, which fixes one test class; the report flags
  it. An app-wide setting would fix both test classes; the model listed it as an option but
  couldn't edit config files.
- The recipe left a `SimpleModule` call without its receiver (basta `RestClient`); kept fix.

**`SPRING_SECURITY_7`**: 11 groups in 4 apps, all 11 kept.
- Confirmed in real apps: `AntPathRequestMatcher` (pcss-criminal) and the `DaoAuthenticationProvider`
  constructor (student-mgmt).
- New: `OpenSaml4AuthenticationProvider` and its nested types → `OpenSaml5AuthenticationProvider`
  (`ResponseToken`, `AssertionValidator.withDefaults()`); 7 groups in octri-auth, app green.
- New: `createEvaluationContext(Supplier<Authentication>, ...)` overrides must take
  `Supplier<? extends Authentication>`, like `authorize` (spring-addons, 2 kept).

**`DEPENDENCY_VERSION`**: 5 groups in 3 apps, 2 kept.
- Boot 4's BOM no longer manages Janino: `'dependencies.dependency.version' ... is missing`;
  kept fix pinned 3.1.12 (efm-kosmos).
- A pinned `log4j2.version` 2.17.1 fails to initialise on Boot 4; raised to 2.25.3, app green (jag-scss).
- Blocked, because the fix is a pinned property: `netty.version` 4.1 vs Reactor Netty's need for
  4.2 (`NoClassDefFoundError: io/netty/channel/MultiThreadIoEventLoopGroup`, efm-kosmos), and
  `junit-jupiter.version` 5.12 vs Spring Framework 7's `SpringExtension` (`NoSuchMethodError`, basta).

**`TEST_SUPPORT`**: 1 group, 0 kept. `@WebMvcTest` slices failed with no `CacheManager`
because the app has `@EnableCaching` (banking-system). The classifier put the same symptom in
`TEST_SUPPORT` once and `MODULE_RELOCATION` three times; none was fixed before the budget ran out.

**`FORMATTING`**: spotless was found and run after each patch in hawkbit, pcss-criminal and
swim-dispatch. In pcss-criminal it exited 1 after two kept patches, while the build was still red.

**`ENVIRONMENT`**: no error group was classified as environment. 3 tests were left out up front
because they need Docker or a database (banking-system, basta, student-mgmt; `exclude_tests` in
`bench/apps.yaml`).

**`PROPERTY_RENAMED`, `UNSUPPORTED_COMPONENT`**: not seen.

### Candidates for new classes (from `UNKNOWN`)

48 `UNKNOWN` groups in 9 apps, 15 kept. They cluster:

| Candidate | Seen in | Signals | Outcome |
| --- | --- | --- | --- |
| Generated code on `javax.*` | ebsconet *(heldout)*, petclinic-rest | `package javax.validation does not exist` etc. in files under `target/generated-sources` (openapi-generator) | 0 kept; every one blocked. The fix is `useJakartaEe` / `useSpringBoot3` in the generator's pom config, so a person must allow pom edits |
| Spring Framework 7 removals | basta, oebs-fullmakt, petclinic-rest | `org.springframework.orm.hibernate5` gone; `setUseTrailingSlashMatch` gone; one-argument `ContentCachingRequestWrapper` gone; `HttpHeaders` no longer a `MultiValueMap` (`entrySet()` → `headerSet()`) | 7 kept; oebs-fullmakt green |
| Spring WS 5 | jag-scss, pcss-criminal | `cannot find symbol: class WsConfigurerAdapter` → implement `WsConfigurer` | 2 kept; jag-scss green |
| Lost transitive dependency | banking-system, basta | `package org.checkerframework... / com.sun.xml.txw2.annotation does not exist` on stray imports | 4 kept, by removing the unused import |
| Build plugin or code generator errors | pcss-criminal, promregator, ebsconet *(heldout)* | JAXB/xjc `Error while parsing schema(s)`, Kotlin plugin `Unknown -Xjsr305 mode`, OpenAPI `Illegal schema found` | 0 kept: no editable file without `--allow-build-edits` |
| Hibernate 7 and Lombok | hawkbit *(heldout)* | `QuerySqmImpl` gone; Lombok `builderClassName cannot be "Builder"` | 2 kept |
| Actuator API change | pcss-criminal | `HealthEndpoint.health()` returns `HealthDescriptor`; test stubbing must change | blocked: the test-file rule allows only imports and types |

The first and the build-plugin rows, plus the pinned properties under `DEPENDENCY_VERSION`, are
the same problem: the fix lives in `pom.xml` build configuration, which no class allows without
`--allow-build-edits`. They account for most `BLOCKED` errors in this run.
