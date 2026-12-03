# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.14 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

This run finished GREEN, upgrading Spring Boot from 3.5.14 to 4.2.0 on branch `ferryman/boot4`, and stopped because the build is green, with all 28 tests passing before and after and no errors left. The whole change came from the automated recipe, with no formatter edits and no model calls: 23 lines added and 14 deleted across 6 files, including `pom.xml`, two security classes and three controller/service tests. The main thing to review is the recipe's edits to `JwtAccessDeniedHandler.java` and `JwtAuthenticationEntryPoint.java`. These classes decide how unauthorized and forbidden requests are answered, and a passing build does not prove the responses are unchanged beyond what the 28 tests cover.

Worth a second look:
- `AdminControllerTest.java` and `AuthServiceImplTest.java` are flagged for both security and test changes, so confirm the recipe's edits still exercise the same security paths, even though TestGuard reports their assertions unchanged.
- Check `pom.xml` for the dependency and version changes the recipe made as part of the move to 4.2.0.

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
| report | 1 | US$0.01 |
| **Total** | **1** | **US$0.01** |

1712 input and 377 output tokens.

---

Run `20261202-225051-8585`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
