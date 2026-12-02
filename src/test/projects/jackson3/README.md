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

- **Baseline (3.5.6):** green, 2 tests.
- **After the OpenRewrite recipe:** probably still green, because the recipe adds the
  `spring-boot-jackson2` compatibility module and leaves Jackson 2 code alone.
  Record what actually happens in the first Docker run.
- **Red-to-green test for step 7:** remove `spring-boot-jackson2` from the pom. The build
  then fails with `JACKSON_3` compile errors. Ferryman must fix them until both tests pass
  with no `com.fasterxml.jackson.core` or `com.fasterxml.jackson.databind` imports left and
  without changing either test's assertions.
