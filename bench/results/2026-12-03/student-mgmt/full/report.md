# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This upgrade from Spring Boot 3.5.16 to 4.2.0 ended PARTIAL: the run stopped because every remaining error was blocked or reported, and 3 of 122 tests now fail where none did before. The recipe updated `pom.xml`, `StudentServiceImpl.java` and the four controller tests. Two model patches were kept. The first adapts `SecurityConfig.java` to Spring Security 7, which removed `DaoAuthenticationProvider`'s no-arg constructor and `setUserDetailsService`, so the `UserDetailsService` is now passed through the constructor. The second adds a 9-line customizer in `StudentController.java` that restores Jackson 2's name-based enum serialization. Check that `StudentController.java` change first. It changes main code to make `StudentControllerTest` pass, and it fixes in a single controller a problem that also breaks `CourseControllerTest.java:311`, where `HttpStatus` now serializes as "400 BAD_REQUEST". Your choice among the blocked options, such as an application-wide setting, may make this patch redundant.

Worth a second look:
- The `SecurityConfig.java` patch is meant to leave the password encoder unchanged, so confirm that authentication wiring behaves the same as before.
- The run used 6 model calls for US$0.32 in total.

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

### Main code changed to fix a test failure

A test failed and main code was changed to make it pass. Check the test was wrong to fail.

- `src/main/java/com/sagar/sms/controller/StudentController.java`: patch (call 4, JACKSON_3)

## Decisions for you

- [ ] **TEST CourseControllerTest.java:311**: model says a person must decide: Jackson 3 writes enums with `toString()` by default, so `HttpStatus` now serializes as "400 BAD_REQUEST". The proper fix is outside the editable files. Options:
  1. Add `spring.jackson.datatype.enum.write-enums-using-to-string=false` to `application.properties`.
  2. Add a `JsonMapperBuilderCustomizer` config class that disables `EnumFeature.WRITE_ENUMS_USING_TO_STRING`.
  3. Change the error DTO to serialize `status.name()`.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 122 | 122 |
| Run / failures / errors / skipped | 122 / 0 / 0 / 0 | 122 / 3 / 0 / 0 |

**3 tests fail after the upgrade.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 6 | +66 -57 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: SPRING_SECURITY_7 (1 patch) | 1 | +1 -2 |
| Fix loop: JACKSON_3 (1 patch) | 1 | +9 -0 |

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
   - Why: Spring Security 7 removed DaoAuthenticationProvider's no-arg constructor and setUserDetailsService; pass UserDetailsService via constructor, keep password encoder unchanged.
2. **JACKSON_3** for TEST StudentControllerTest.java (model call 4, attempt 1, US$0.14)
   - Files: `src/main/java/com/sagar/sms/controller/StudentController.java`
   - Why: Jackson 3 writes enums with toString() by default. HttpStatus.toString() gives "404 NOT_FOUND". The customizer brings back Jackson 2 name-based enum serialization; config files aren't editable.
   - Note: made to fix a test failure

## Errors left

3 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.05 |
| fix | 3 | US$0.27 |
| report | 1 | US$0.02 |
| **Total** | **7** | **US$0.34** |

53514 input and 6288 output tokens.

---

Run `20261203-090519-e13f`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
