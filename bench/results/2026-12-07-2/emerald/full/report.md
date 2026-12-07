# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.14 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The run finished GREEN, upgrading Spring Boot from 3.5.14 to 4.2.0, and stopped because the build is green, with all 28 tests passing before and after. The main change came entirely from the recipe, with no model calls and no formatter changes. It touched 6 files: `pom.xml`, two security classes (`JwtAccessDeniedHandler` and `JwtAuthenticationEntryPoint`) and three test classes. The most important thing to check is the recipe's edits to `JwtAccessDeniedHandler.java` and `JwtAuthenticationEntryPoint.java`. These classes handle rejected and unauthenticated requests, and the run data does not show whether the 28 tests exercise those paths.

Worth a second look:
- The recipe edited `AdminControllerTest.java`, `AuthControllerTest.java` and `AuthServiceImplTest.java`. TestGuard reports their assertions unchanged, but `AdminControllerTest.java` and `AuthServiceImplTest.java` are also flagged as security-related, so confirm their setup still tests the same security behaviour.
- Review the dependency changes in `pom.xml` directly, because the run data doesn't say which artifacts the recipe changed.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/me/romangulevatiy/emerald/security/JwtAccessDeniedHandler.java`: recipe
- `src/main/java/me/romangulevatiy/emerald/security/JwtAuthenticationEntryPoint.java`: recipe
- `src/test/java/me/romangulevatiy/emerald/controller/AdminControllerTest.java`: recipe
- `src/test/java/me/romangulevatiy/emerald/service/impl/AuthServiceImplTest.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/me/romangulevatiy/emerald/controller/AdminControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/me/romangulevatiy/emerald/controller/AuthControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/me/romangulevatiy/emerald/service/impl/AuthServiceImplTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 28 | 28 |
| Run / failures / errors / skipped | 28 / 0 / 0 / 0 | 28 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 6 | +23 -14 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/java/me/romangulevatiy/emerald/security/JwtAccessDeniedHandler.java`
- `src/main/java/me/romangulevatiy/emerald/security/JwtAuthenticationEntryPoint.java`
- `src/test/java/me/romangulevatiy/emerald/controller/AdminControllerTest.java`
- `src/test/java/me/romangulevatiy/emerald/controller/AuthControllerTest.java`
- `src/test/java/me/romangulevatiy/emerald/service/impl/AuthServiceImplTest.java`

## Model calls

| Step | Calls | Cost |
|---|---|---|
| report | 1 | US$0.02 |
| **Total** | **1** | **US$0.02** |

1713 input and 412 output tokens.

---

Run `20261207-132652-aefd`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
