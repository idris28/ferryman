# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.15 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

The upgrade from Spring Boot 3.5.15 to 4.2.0 ended PARTIAL: the run stopped because every remaining error is blocked or reported, leaving 33 errors, and tests went from 44 passing to 36 run with 17 failures and 15 errors. The recipe changed 19 files, and the model kept one fix in `SoapConfig.java`, which now implements `WsConfigurer` in place of the removed `WsConfigurerAdapter` and uses `JacksonJsonHttpMessageConverter` so it keeps the same Jackson 3 mapper. The main thing to check is the `log4j2.version=2.17.1` override in `pom.xml`, because all four blocked test errors trace back to it. Raising it to 2.24.3 or 2.25.x cleared the original error but led to an ApplicationContext load failure whose root cause the error reports don't show. The model suggests a logging-binding conflict with splunk-library-javalogging as a possible cause, but the run did not confirm this.

Worth a second look:
- `SecurityConfig.java` and `MyBasicAuthenticationEntryPoint.java` were changed by the recipe, and the failing test suite can't currently confirm their behaviour.
- The run executed 8 fewer tests than before (36 vs 44), so some tests are not running at all, not just failing.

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

- [ ] **TEST FileControllerTests.java:32**: model says a person must decide: The `log4j2.version=2.17.1` pin is too old for Spring Framework 7's commons-logging bridge. Removing it was rejected (needs build-edit permission). Bumping it to 2.25.3 caused ApplicationContext load failures in other tests. Options: (a) allow build edits so the property can be removed and the Boot BOM manages Log4j; (b) choose a specific Log4j version yourself.
- [ ] **TEST FileControllerTests.java:32**: model says a person must decide: Raising `log4j2.version` to 2.25.x fixes this error, as attempts 9 and 11 showed. It then exposes an ApplicationContext load failure whose root cause isn't shown. A person must provide that cause (full stack trace). Options:
  1. Remove the `log4j2.version` override (needs `--allow-build-edits`).
  2. Align the pinned `spring-security-crypto`, okhttp or splunk versions.
  3. Fix the bean wiring.
- [ ] **TEST CourtController.java:180**: model says a person must decide: Pinned log4j 2.17.1 breaks `LogManager` initialisation. Raising it to 2.24.3 or 2.25.3 (attempts 14–16) breaks Spring context loading instead. That suggests a logging-binding conflict, likely from splunk-library-javalogging. A version change alone can't fix it. Someone must choose one of these:
  1. Remove the `log4j2.version` override and exclude the conflicting log4j jars from splunk.
  2. Upgrade or replace splunk-library-javalogging.
  3. Drop the Splunk runtime dependency.
- [ ] **TEST ca.bc.gov.open.scss.CommonTests#initializationError**: model says a person must decide: The `log4j2.version=2.17.1` override causes this error. Bumping it (attempts 19 and 21) cleared it but exposed an unrelated ApplicationContext failure. The error report does not show the cause of that failure. Removing the override needs build-edit permission. Options: (a) Allow removing the `log4j2.version` and `snakeyaml.version` overrides. (b) Accept the 2.25.x bump and handle the context failure as a separate error.
- [ ] **OTHER **: no kept fix after 4 attempts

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
   - Why: WsConfigurerAdapter is gone, so implement WsConfigurer, which has default methods. The Jackson 2 converter becomes JacksonJsonHttpMessageConverter so it keeps using the same Jackson 3 mapper.

## Errors left

33 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 6 | US$0.13 |
| fix | 21 | US$2.27 |
| report | 1 | US$0.03 |
| **Total** | **28** | **US$2.43** |

398971 input and 41568 output tokens.

---

Run `20261207-114802-0f7d`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
