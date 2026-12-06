# Fixture: jackson3-config

A Spring Boot 3.5.6 app with one place for its JSON settings: `JacksonConfig` (a `SimpleModule` bean that writes
amounts as strings) plus `spring.jackson.*` lines in `application.properties`. Five tests (`AccountsJsonTest`) pin
the JSON contract, including `"status": "NOT_FOUND"` for an `HttpStatus` field.

## What the recipe does (recorded, rewrite-spring 6.37.1, parent 4.2.0)

It moves `JacksonConfig` to Jackson 3 and the app compiles, but Jackson 3 writes enums with `toString()`: two tests
fail with `expected:<NOT_FOUND> but was:<404 NOT_FOUND>` (`maven-output/jackson3-config-after-recipe.txt`), the
student-mgmt case from the 2026-12-03 bench.

One `JsonMapperBuilderCustomizer` bean in the existing `JacksonConfig`
(`builder.disable(EnumFeature.WRITE_ENUMS_USING_TO_STRING)`) makes all 5 pass (`jackson3-config-fixed.txt`). For a
JACKSON_3 error Ferryman now offers `JacksonConfig` for editing and shows the `spring.jackson` settings read-only
(`ContextBuilderTest`), so the fix can land there instead of in one controller.
