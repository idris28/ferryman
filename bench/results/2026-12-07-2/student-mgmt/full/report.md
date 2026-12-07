# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

This run finished GREEN, upgrading Spring Boot from 3.5.16 to 4.2.0 on branch ferryman/boot4. It stopped because the build is green, with all 122 tests passing both before and after. The main change is the recipe's update of pom.xml and five Java files, plus three model patches. One patch adapts `SecurityConfig.java` to Spring Security 7, which removed the no-arg `DaoAuthenticationProvider` constructor and `setUserDetailsService`. Two patches handle Jackson 3, which writes enums with `toString()`; a new `JacksonConfig.java` customizer restores enum names, and the controller tests import it. The most important thing to check is `SecurityConfig.java`: the `UserDetailsService` now goes through the constructor and the password encoder is meant to be kept, and an error in this wiring would affect authentication.

Worth a second look:
- `JacksonConfig.java` changes enum serialization for the whole app, not just the tests, so any JSON client that depends on enum output is affected.
- `StudentControllerTest.java` and `CourseControllerTest.java` now import `JacksonConfig` because `@WebMvcTest` skips `@Configuration` classes, so other `@WebMvcTest` slices without that import would not get the customizer.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/test/java/com/sagar/sms/controller/StudentControllerTest.java`: recipe, patch (call 4, JACKSON_3)
- `src/main/java/com/sagar/sms/config/SecurityConfig.java`: patch (call 2, SPRING_SECURITY_7)
- `src/main/java/com/sagar/sms/JacksonConfig.java`: patch (call 4, JACKSON_3)

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/com/sagar/sms/controller/CourseControllerTest.java`: recipe; assertions unchanged (checked by TestGuard), patch (call 6, JACKSON_3)
- `src/test/java/com/sagar/sms/controller/EnrollmentControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/sagar/sms/controller/StudentControllerTest.java`: recipe; assertions unchanged (checked by TestGuard), patch (call 4, JACKSON_3)
- `src/test/java/com/sagar/sms/controller/UserControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 122 | 122 |
| Run / failures / errors / skipped | 122 / 0 / 0 / 0 | 122 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 6 | +66 -57 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: SPRING_SECURITY_7 (1 patch) | 1 | +1 -2 |
| Fix loop: JACKSON_3 (2 patches) | 3 | +22 -0 |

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
   - Why: Spring Security 7 removed the no-arg DaoAuthenticationProvider constructor and setUserDetailsService. The UserDetailsService now goes to the constructor; the password encoder is kept.
2. **JACKSON_3** for TEST StudentControllerTest.java (model call 4, attempt 1, US$0.17)
   - Files: `src/main/java/com/sagar/sms/JacksonConfig.java`, `src/test/java/com/sagar/sms/controller/StudentControllerTest.java`
   - Why: Jackson 3 writes enums with toString(). An app-wide customizer restores enum names. The test imports it because @WebMvcTest skips @Configuration classes.
3. **JACKSON_3** for TEST CourseControllerTest.java (model call 6, attempt 1, US$0.11)
   - Files: `src/test/java/com/sagar/sms/controller/CourseControllerTest.java`
   - Why: The @WebMvcTest slice skips user @Configuration classes, so JacksonConfig's enum-name customizer never loaded. Importing it restores `BAD_REQUEST` serialization.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.06 |
| fix | 3 | US$0.31 |
| report | 1 | US$0.02 |
| **Total** | **7** | **US$0.39** |

57869 input and 7904 output tokens.

---

Run `20261207-134711-d050`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
