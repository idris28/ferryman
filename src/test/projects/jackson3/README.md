# Fixture: jackson3

A small Spring Boot 3.5.6 web app that uses Jackson 2 the way real apps do, so Ferryman's
`JACKSON_3` fix strategy has something real to migrate.

## What it uses (Jackson 2 / Boot 3)

| File | Jackson 2 usage | Boot 4 / Jackson 3 target |
| --- | --- | --- |
| `JacksonConfig` | `Jackson2ObjectMapperBuilderCustomizer` bean | `JsonMapperBuilderCustomizer` |
| `JacksonConfig` | `SimpleModule` bean (`com.fasterxml.jackson.databind.module`) | `tools.jackson.databind.module.SimpleModule` |
| `MoneySerializer` | `JsonSerializer`, `SerializerProvider`, `throws IOException` | `ValueSerializer`, `SerializationContext`, no checked exception |
| `OrderJsonService` | injects `ObjectMapper`, catches `JsonProcessingException` | `JsonMapper`, `JacksonException` (unchecked) |
| `JacksonConfig` | `@JsonInclude` annotation | unchanged: annotations stay in `com.fasterxml.jackson.annotation` |

## Tests (2, their assertions must not change)

- `OrderControllerTest`: HTTP JSON has `total = "12.50 INR"`, ISO date, no `note` field.
- `OrderJsonServiceTest`: the injected mapper applies the same settings.

## Expected behaviour

- **Baseline (3.5.6):** green, 2 tests (first Docker run).
- **After the OpenRewrite recipe (rewrite-spring 6.37.1, parent bumped to 4.2.0): red.**
  Recorded in the first Docker run. The recipe did **not** add `spring-boot-jackson2`.
  It changed:
  - `pom.xml`: parent 3.5.6 -> 4.2.0, `spring-boot-starter-web` -> `spring-boot-starter-webmvc`,
    added `spring-boot-starter-webmvc-test` (test scope)
  - `MoneySerializer`: `ValueSerializer`, `SerializationContext`, `tools.jackson` imports,
    no `throws IOException`
  - `OrderJsonService`: `tools.jackson.databind.ObjectMapper`, catches `JacksonException`
  - `JacksonConfig`: `SimpleModule` import moved to `tools.jackson.databind.module`
  - `OrderControllerTest`: `AutoConfigureMockMvc` import moved to
    `org.springframework.boot.webmvc.test.autoconfigure`

  It left `Jackson2ObjectMapperBuilderCustomizer` in `JacksonConfig`, so the build fails
  with 2 compile errors there (`package org.springframework.boot.autoconfigure.jackson does
  not exist`, `cannot find symbol: class Jackson2ObjectMapperBuilderCustomizer`).
- **Red-to-green test for step 7:** start from the state the recipe leaves. Ferryman must
  fix the build until both tests pass with no `com.fasterxml.jackson.core` or
  `com.fasterxml.jackson.databind` imports left and without changing either test's
  assertions.
