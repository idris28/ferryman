# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.15 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This upgrade from Spring Boot 3.5.15 to 4.2.0 is PARTIAL, and it stopped because every remaining error is either blocked or reported. That leaves 33 errors, and the test run went from 44 passing tests to 36 executed, with 17 failures and 15 errors. The automated recipe changed 19 files. The one model fix that was kept updates `SoapConfig.java`: it implements `WsConfigurer` because `WsConfigurerAdapter` was removed, and it moves the Jackson 3 mapper to `JacksonJsonHttpMessageConverter`. The most important thing to settle is the `log4j2.version=2.17.1` override in `pom.xml`, because every blocked item traces back to it. That pin conflicts with Spring Framework 7's commons-logging, and the run couldn't change it without `--allow-build-edits`. When an attempt raised it to 2.25.3, logging worked again, but ApplicationContext load failures with an unknown cause appeared.

Worth a second look:
- The recipe changed `SecurityConfig.java` and `MyBasicAuthenticationEntryPoint.java`, and the test suite can't confirm their behaviour while the test context fails to load.
- 8 fewer tests ran after the upgrade (36 vs 44), and `CommonTests#initializationError` suggests some test classes didn't start at all.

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

- [ ] **TEST FileControllerTests.java:32**: model says a person must decide: The `log4j2.version=2.17.1` pin breaks logging. Removing it needs `--allow-build-edits`. Bumping it to 2.25.3 (attempt 5) fixes logging but exposes ApplicationContext load failures with an unknown cause. Options:
  1. Allow build edits and remove the pin.
  2. Accept the 2.25.3 bump and investigate the context failures separately.
  3. Pick another log4j version.
- [ ] **TEST FileControllerTests.java:32**: no kept fix after 4 attempts
- [ ] **TEST CourtController.java:180**: model says a person must decide: The root cause is the `log4j2.version=2.17.1` override in pom.xml. It pins an old log4j-api that fails to initialize under Spring Framework 7's commons-logging. Changing that property is rejected without `--allow-build-edits`. Options: (a) Allow build edits and remove the property. (b) Allow build edits and raise it to a 2.24+ version.
- [ ] **TEST ca.bc.gov.open.scss.CommonTests#initializationError**: model says a person must decide: Pinned log4j 2.17.1 breaks commons-logging. Raising it to the Boot-managed version (2.25.3) fixes this, but exposes a separate ApplicationContext failure whose root cause isn't shown. Options:
  1. Accept log4j 2.25.3 (or delete the `log4j2.version` property) and fix the context failure as its own error.
  2. Provide the full context-failure stack trace.
- [ ] **OTHER **: model says a person must decide: The `log4j2.version=2.17.1` pin overrides the Boot 4 BOM and probably causes the `StatusLogger` failure. Changing that property is a build edit, which was rejected. Options:
  1. Re-run with `--allow-build-edits` to remove the pin, or raise it to the BOM's log4j2 version.
  2. Exclude Log4j from the dependency that brings it in.
  3. Keep the pin and accept the failing tests.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 44 | 36 |
| Run / failures / errors / skipped | 44 / 0 / 0 / 0 | 36 / 17 / 15 / 0 |

**32 tests fail after the upgrade.**

**Fewer tests ran after the upgrade than before.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 19 | +227 -221 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: SPRING_FRAMEWORK_7 (1 patch) | 1 | +5 -7 |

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

1. **SPRING_FRAMEWORK_7** for COMPILE SoapConfig.java (model call 3, attempt 2, US$0.06)
   - Files: `src/main/java/ca/bc/gov/open/scss/configuration/SoapConfig.java`
   - Why: WsConfigurerAdapter was removed, so implement WsConfigurer, which has default methods. The Jackson 3 mapper now goes to JacksonJsonHttpMessageConverter, which replaces Jackson 2's MappingJackson2HttpMessageConverter.

## Errors left

33 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 6 | US$0.13 |
| fix | 17 | US$1.58 |
| report | 1 | US$0.02 |
| **Total** | **24** | **US$1.74** |

295717 input and 27926 output tokens.

---

Run `20261207-133941-e3aa`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
