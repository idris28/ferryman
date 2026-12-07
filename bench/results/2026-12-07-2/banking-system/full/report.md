# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (cost budget reached (US$2.902212 of US$3.00 spent)).

## Summary

This run is PARTIAL: the upgrade from Spring Boot 3.5.16 to 4.2.0 stopped when the cost budget was reached (US$2.90 of US$3.00 spent), and 17 of the 60 tests now error where all 60 passed before. The recipe updated `pom.xml` and seven source and test files. Two model fixes were kept: removing a stray checkerframework import from `TransactionServiceImpl.java`, and moving `RedisCacheConfig.java` to Jackson 3, with default typing set on the builder and `GenericJacksonJsonRedisSerializer` as the serializer. The most important thing to check is the cache failure the model blamed for the remaining errors in `AccountControllerTest`, `TransactionControllerTest`, `UserControllerTest` and `JwtServiceTest`. Resolving it needs a person to pick between `@AutoConfigureCache` on those test classes and moving `@EnableCaching` out of `BankingSystemApplication` into its own `@Configuration` class. Until that is decided, the branch `ferryman/boot4` is not ready to merge.

Worth a second look:
- `JwtAuthenticationFilter.java` was changed by the recipe alone, and with `JwtServiceTest` still erroring, the tests do not confirm its behaviour after the upgrade.
- The Redis serializer and default-typing change in `RedisCacheConfig.java` affects how cached data is written and read, and no passing test covers it.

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

- [ ] **TEST com.banking.security.JwtServiceTest#extractEmail_shouldReturnNullForNullToken**: no kept fix after 4 attempts
- [ ] **TEST com.banking.controller.UserControllerTest#register_shouldReturnCreated**: model says a person must decide: Attempt 12 fixed this test. The reported "new" errors are probably the same cache failure in AccountControllerTest, TransactionControllerTest and JwtServiceTest, which I cannot edit. Options: allow `@AutoConfigureCache` (spring-boot-starter-cache-test) on all four test classes; or move `@EnableCaching` from `BankingSystemApplication` into its own `@Configuration` class.
- [ ] **TEST com.banking.controller.TransactionControllerTest#getTransactionById_shouldReturnOk**: no kept fix after 4 attempts

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 60 | 60 |
| Run / failures / errors / skipped | 60 / 0 / 0 / 0 | 60 / 0 / 17 / 0 |

**17 tests fail after the upgrade.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 8 | +40 -27 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: UNKNOWN (1 patch) | 1 | +0 -1 |
| Fix loop: JACKSON_3 (1 patch) | 1 | +11 -9 |

### Recipe

- `pom.xml`
- `src/main/java/com/banking/config/RedisCacheConfig.java`
- `src/main/java/com/banking/security/JwtAuthenticationFilter.java`
- `src/test/java/com/banking/controller/AccountControllerTest.java`
- `src/test/java/com/banking/controller/TransactionControllerTest.java`
- `src/test/java/com/banking/controller/UserControllerTest.java`
- `src/test/java/com/banking/security/JwtServiceTest.java`
- `src/test/java/com/banking/security/SecurityUtillsTest.java`

### Kept patches

1. **UNKNOWN** for COMPILE TransactionServiceImpl.java (model call 2, attempt 1, US$0.02)
   - Files: `src/main/java/com/banking/service/impl/TransactionServiceImpl.java`
   - Why: Unused accidental IDE import of checkerframework `C`; the transitive dependency is gone after the upgrade, so removing the import fixes compilation.
2. **JACKSON_3** for COMPILE RedisCacheConfig.java (model call 4, attempt 1, US$0.11)
   - Files: `src/main/java/com/banking/config/RedisCacheConfig.java`
   - Why: Jackson 3 mappers are immutable, so default typing is set on the builder. `DefaultTyping` is top-level; the Jackson 3 Redis serializer is `GenericJacksonJsonRedisSerializer`.

## Errors left

17 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 6 | US$0.22 |
| fix | 13 | US$2.69 |
| report | 1 | US$0.02 |
| **Total** | **20** | **US$2.92** |

512085 input and 43707 output tokens.

---

Run `20261207-132707-5528`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
