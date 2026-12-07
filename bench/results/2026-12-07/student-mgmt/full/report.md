# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This upgrade from Spring Boot 3.5.16 to 4.2.0 ended PARTIAL: every remaining error is blocked or reported. That leaves 9 of 122 tests failing, where all 122 passed before. The recipe updated `pom.xml`, `StudentServiceImpl.java` and the four controller tests, with their assertions unchanged. One model patch fixed the compile error in `SecurityConfig.java`. Spring Security 7 removed `DaoAuthenticationProvider`'s no-arg constructor and `setUserDetailsService`, so the patch now passes the `UserDetailsService` to the constructor and keeps the password encoder. The most important thing to check is the remaining test failures in `StudentControllerTest.java` (lines 167 and 360). The model traced them to Jackson 3 writing enums such as `HttpStatus` with `toString()`. The fix needs an app-wide mapper setting that no one has chosen yet, so the branch won't pass until someone picks one of the reported options.

Worth a second look:
- `SecurityConfig.java` changes how authentication is wired, so confirm the password encoder is still applied as intended.
- Two of the reported options use property names the model marked as unverified, so check them before relying on them.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/test/java/com/sagar/sms/controller/StudentControllerTest.java`: recipe
- `src/main/java/com/sagar/sms/config/SecurityConfig.java`: patch (call 2, SPRING_SECURITY_7)

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/com/sagar/sms/controller/CourseControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/sagar/sms/controller/EnrollmentControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/sagar/sms/controller/StudentControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/sagar/sms/controller/UserControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

- [ ] **TEST StudentControllerTest.java:167**: model says a person must decide: The fix belongs in app-wide mapper config, but no config class or application properties are editable, and a controller/filter bean is forbidden. Options:
  1. Add a `JsonMapperBuilderCustomizer` bean calling `builder.disable(EnumFeature.WRITE_ENUMS_USING_TO_STRING)` in a config class.
  2. Set `spring.jackson.datatype.enum.write-enums-using-to-string=false` (unverified name).
  3. Set `spring.jackson.use-jackson2-defaults=true` (unverified name).
- [ ] **TEST StudentControllerTest.java:360**: model says a person must decide: The fix belongs in an app-wide `JsonMapperBuilderCustomizer`, and no Jackson config class is editable. Jackson 3 writes `HttpStatus` with `toString()`. Options:
  1. Allow creating or editing a config class (e.g. `JacksonConfig`) with `builder.disable(EnumFeature.WRITE_ENUMS_USING_TO_STRING)`.
  2. Allow editing the error-response DTO or the exception handler so it writes `status.name()`.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 122 | 122 |
| Run / failures / errors / skipped | 122 / 0 / 0 / 0 | 122 / 9 / 0 / 0 |

**9 tests fail after the upgrade.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 6 | +66 -57 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: SPRING_SECURITY_7 (1 patch) | 1 | +1 -2 |

### Recipe

- `pom.xml`
- `src/main/java/com/sagar/sms/services/StudentServiceImpl.java`
- `src/test/java/com/sagar/sms/controller/CourseControllerTest.java`
- `src/test/java/com/sagar/sms/controller/EnrollmentControllerTest.java`
- `src/test/java/com/sagar/sms/controller/StudentControllerTest.java`
- `src/test/java/com/sagar/sms/controller/UserControllerTest.java`

### Kept patches

1. **SPRING_SECURITY_7** for COMPILE SecurityConfig.java (model call 2, attempt 1, US$0.03)
   - Files: `src/main/java/com/sagar/sms/config/SecurityConfig.java`
   - Why: Spring Security 7 removed DaoAuthenticationProvider's no-arg constructor and setUserDetailsService; pass UserDetailsService to the constructor and keep the password encoder.

## Errors left

9 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.06 |
| fix | 3 | US$0.21 |
| report | 1 | US$0.02 |
| **Total** | **7** | **US$0.29** |

56507 input and 3103 output tokens.

---

Run `20261207-115731-8ef0`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
