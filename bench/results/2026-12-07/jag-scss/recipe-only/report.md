# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.15 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/ca/bc/gov/open/scss/configuration/MyBasicAuthenticationEntryPoint.java`: recipe
- `src/main/java/ca/bc/gov/open/scss/configuration/SecurityConfig.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/ca/bc/gov/open/scss/CommonTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/CourtControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/FileControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/HealthControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/NotificationControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/ca/bc/gov/open/scss/OrdsErrorTests.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 44 | none |
| Run / failures / errors / skipped | 44 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 19 | +227 -221 |
| Project formatter (Stage 1b) | 0 | - |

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

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-114622-0986`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
