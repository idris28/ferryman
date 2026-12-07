# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/com/banking/security/JwtAuthenticationFilter.java`: recipe
- `src/test/java/com/banking/security/SecurityUtillsTest.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/com/banking/controller/AccountControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/banking/controller/TransactionControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/banking/controller/UserControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/banking/security/JwtServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/com/banking/security/SecurityUtillsTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 60 | none |
| Run / failures / errors / skipped | 60 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 8 | +40 -27 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/java/com/banking/config/RedisCacheConfig.java`
- `src/main/java/com/banking/security/JwtAuthenticationFilter.java`
- `src/test/java/com/banking/controller/AccountControllerTest.java`
- `src/test/java/com/banking/controller/TransactionControllerTest.java`
- `src/test/java/com/banking/controller/UserControllerTest.java`
- `src/test/java/com/banking/security/JwtServiceTest.java`
- `src/test/java/com/banking/security/SecurityUtillsTest.java`

## Errors left

1 error is still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261207-090204-4422`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
