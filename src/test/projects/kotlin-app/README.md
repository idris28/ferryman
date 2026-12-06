# Fixture: kotlin-app

A Spring Boot 3.5.6 app written in Kotlin (`src/main/kotlin`, `src/test/kotlin`, kotlin-maven-plugin with the
`spring` all-open plugin), with two things promregator and other Kotlin apps have:

- `<arg>-Xjsr305=strict -Xopt-in=kotlin.RequiresOptIn</arg>`: two flags in one argument. Boot 3.5's Kotlin accepts
  it; Kotlin 2.4.21 (Boot 4.2) doesn't.
- `HarbourErrorAttributes.kt` extends `org.springframework.boot.web.servlet.error.DefaultErrorAttributes`, which
  moved in Boot 4.

Five tests (`ShipsTest.kt`) pin the JSON and the error body, which names the service.

## What the recipe does (recorded, rewrite-spring 6.37.1, parent 4.2.0)

It updates the pom and the Kotlin test (`TestRestTemplate` moves, `@AutoConfigureTestRestTemplate` is added), but it
leaves the import in `HarbourErrorAttributes.kt` alone. Fixed by hand in the sandbox, one step at a time:

1. After the recipe: `Unknown -Xjsr305 mode: strict -Xopt-in=kotlin.RequiresOptIn`
   (`maven-output/kotlin-app-after-recipe.txt`).
2. One `<arg>` per flag, same flags (a BUILD_CONFIG change): kotlinc now reports 4 errors in
   `HarbourErrorAttributes.kt` (`kotlin-app-args-split.txt`).
3. Import `org.springframework.boot.webmvc.error.DefaultErrorAttributes`, return `MutableMap<String, Any?>` (Boot 4's
   signature), and add `spring-boot-starter-restclient` (test scope) for `TestRestTemplate`: green, 5 tests
   (`kotlin-app-fixed.txt`).
