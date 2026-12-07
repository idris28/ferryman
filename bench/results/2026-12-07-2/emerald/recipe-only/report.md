# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.14 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

_Summary not available: recipe-only run, no model calls_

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

None: the recipe and the project formatter did everything.

---

Run `20261207-132616-1076`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
