# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.15 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The upgrade from Spring Boot 3.5.15 to 4.2.0 is GREEN on branch `ferryman/boot4`, and the run stopped because the build is green, with all 44 tests passing before and after. Most of the change came from the recipe across 19 files, and two model patches were kept on top of it. The first patch rewrites `SoapConfig.java` to implement `WsConfigurer` in place of the removed `WsConfigurerAdapter`. It also swaps the Jackson 2 converter for Spring 7's `JacksonJsonHttpMessageConverter` backed by a Jackson 3 `JsonMapper`. The most important thing to check is the second patch, which bumps the pinned log4j-api from 2.17.1 to 2.25.3 in `pom.xml` to fix a failure in `FileControllerTests.java`. It was made in main code to get a test passing, so confirm the version matches the Log4j line Boot 4 actually manages, or drop the pin and let Boot manage it.

Worth a second look:
- The `SoapConfig.java` converter switch moves JSON serialization to Jackson 3, so check that the custom `InstantSerializer` and `InstantDeserializer` (also touched by the recipe) still apply where they are needed.
- `SecurityConfig.java` and `MyBasicAuthenticationEntryPoint.java` were changed by the recipe alone, and they carry security concerns that a passing test suite may not fully exercise.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/ca/bc/gov/open/scss/configuration/MyBasicAuthenticationEntryPoint.java`: recipe
- `src/main/java/ca/bc/gov/open/scss/configuration/SecurityConfig.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe, patch (call 5, DEPENDENCY_VERSION)

### Test file

Check that every test still checks what it did before.

- `src/test/java/ca/bc/gov/open/scss/CommonTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/CourtControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/FileControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/HealthControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/NotificationControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/OrdsErrorTests.java`: recipe; assertions unchanged (checked by TestGuard)

### Main code changed to fix a test failure

A test failed and main code was changed to make it pass. Check the test was wrong to fail.

- `pom.xml`: patch (call 5, DEPENDENCY_VERSION)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 44 | 44 |
| Run / failures / errors / skipped | 44 / 0 / 0 / 0 | 44 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 19 | +227 -221 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: UNKNOWN (1 patch) | 1 | +6 -7 |
| Fix loop: DEPENDENCY_VERSION (1 patch) | 1 | +1 -1 |

### Recipe

- `pom.xml`
- `src/main/java/ca/bc/gov/open/scss/configuration/MyBasicAuthenticationEntryPoint.java`
- `src/main/java/ca/bc/gov/open/scss/configuration/SecurityConfig.java`
- `src/main/java/ca/bc/gov/open/scss/configuration/SoapConfig.java`
- `src/main/java/ca/bc/gov/open/scss/controllers/CourtController.java`
- `src/main/java/ca/bc/gov/open/scss/controllers/FileController.java`
- `src/main/java/ca/bc/gov/open/scss/controllers/HealthController.java`
- `src/main/java/ca/bc/gov/open/scss/controllers/NotificationController.java`
- `src/main/java/ca/bc/gov/open/scss/models/serializers/InstantDeserializer.java`
- `src/main/java/ca/bc/gov/open/scss/models/serializers/InstantSerializer.java`
- `src/main/resources/application.yml`
- `src/main/resources/logback-spring.xml`
- `src/main/resources/logback.xml`
- `src/test/java/ca/bc/gov/open/scss/CommonTests.java`
- `src/test/java/ca/bc/gov/open/scss/CourtControllerTests.java`
- `src/test/java/ca/bc/gov/open/scss/FileControllerTests.java`
- `src/test/java/ca/bc/gov/open/scss/HealthControllerTests.java`
- `src/test/java/ca/bc/gov/open/scss/NotificationControllerTests.java`
- `src/test/java/ca/bc/gov/open/scss/OrdsErrorTests.java`

### Kept patches

1. **UNKNOWN** for COMPILE SoapConfig.java (model call 3, attempt 2, US$0.07)
   - Files: `src/main/java/ca/bc/gov/open/scss/configuration/SoapConfig.java`
   - Why: WsConfigurerAdapter was removed, so implement WsConfigurer instead. Switch the Jackson 2 converter to Spring 7's JacksonJsonHttpMessageConverter, which takes a Jackson 3 JsonMapper.
2. **DEPENDENCY_VERSION** for TEST FileControllerTests.java (model call 5, attempt 1, US$0.09)
   - Files: `pom.xml`
   - Why: The pinned log4j-api 2.17.1 fails to initialize `StatusLogger`/`PropertiesUtil` on the Boot 4 classpath. 2.25.3 is a current Log4j 2.25 release that should match Boot 4's line.
   - Note: made to fix a test failure

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 2 | US$0.03 |
| fix | 3 | US$0.19 |
| report | 1 | US$0.02 |
| **Total** | **6** | **US$0.24** |

38139 input and 4599 output tokens.

---

Run `20261203-090123-b54e`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
