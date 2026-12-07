# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.14 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

This run finished GREEN, upgrading from Spring Boot 3.5.14 to 4.2.0 on branch `ferryman/boot4`, and stopped because the build is green, with 0 errors left. The upgrade was done entirely by the recipe, which changed 6 files (23 lines added, 14 deleted), with no formatter changes and no model calls. All 28 tests ran and passed both before and after, with no failures, errors or skips. The most important thing to check is the recipe's edits to `JwtAccessDeniedHandler.java` and `JwtAuthenticationEntryPoint.java`. These classes decide how unauthenticated and forbidden requests are answered, and a passing suite of 28 tests does not show that every error path still behaves the same.

Worth a second look:
- The recipe also edited `AdminControllerTest.java`, `AuthControllerTest.java` and `AuthServiceImplTest.java`. TestGuard confirmed their assertions are unchanged, but the security-related setup in `AdminControllerTest.java` and `AuthServiceImplTest.java` should still be read.
- The `pom.xml` changes should be checked to confirm the dependency and version updates are what you expect for Boot 4.2.0.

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

1712 input and 410 output tokens.

---

Run `20261207-090114-676d`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
