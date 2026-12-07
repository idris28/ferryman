# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This Spring Boot upgrade from 3.5.16 to 4.2.0 ended PARTIAL, stopping because every remaining error is blocked or reported. Tests went from 60 passing to 60 run with 17 errors. The main change is the recipe's edit of 8 files, including `pom.xml`, `JwtAuthenticationFilter.java` and the four controller and security test classes. Two model fixes were kept on top of it: Jackson 3 changes in `RedisCacheConfig.java`, which now uses `GenericJacksonJsonRedisSerializer` and builder-based default typing, and removal of a stale checkerframework import in `TransactionServiceImpl.java`. The most important thing to check is the cause of the remaining errors. Boot 4's `@WebMvcTest` no longer sets up a cache, so the `@EnableCaching` on `BankingSystemApplication` fails in every slice test. That is one decision for the whole project, not a per-test patch, so the attempts that fixed single test classes should not be merged as they are.

Worth a second look:
- The `RedisCacheConfig.java` change alters how cached objects are serialized, and no test listed here confirms that entries written before the upgrade can still be read.
- `UserControllerTest#register_shouldReturnCreated` and `TransactionControllerTest#getTransactionById_shouldReturnOk` were blocked with only "no kept fix after 2 attempts", so the run data doesn't show whether they share the caching cause.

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

- [ ] **TEST com.banking.security.JwtServiceTest#extractEmail_shouldReturnNullForNullToken**: model says a person must decide: Boot 4 `@WebMvcTest` no longer auto-configures a cache, so `@EnableCaching` fails in every slice test, not just this one. Patching only this file (as attempt 6 did) leaves the other test classes failing. A person must choose: (a) move `@EnableCaching` from `BankingSystemApplication` into a separate `@Configuration` class; (b) add a test dependency (likely `spring-boot-cache-test`) and use `@AutoConfigureCache`; (c) import `NoOpCacheManager` in every `@WebMvcTest`.
- [ ] **TEST com.banking.controller.UserControllerTest#register_shouldReturnCreated**: no kept fix after 2 attempts
- [ ] **TEST com.banking.controller.TransactionControllerTest#getTransactionById_shouldReturnOk**: no kept fix after 2 attempts
- [ ] **TEST com.banking.controller.AccountControllerTest#deposit_shouldReturnOk**: model says a person must decide: Boot 4's `@WebMvcTest` no longer applies `@AutoConfigureCache`, so `@EnableCaching` fails in every slice test. Attempts 16 and 17 fixed this test, but User, Transaction and JwtService tests fail the same way. The fix needs files outside scope. Options: (a) move `@EnableCaching` from `BankingSystemApplication` to a separate `@Configuration` class; (b) add `@AutoConfigureCache` to every slice test; (c) accept attempt 16 or 17.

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
| Fix loop: JACKSON_3 (1 patch) | 1 | +9 -9 |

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
   - Why: The unused, accidentally auto-imported checkerframework `C` annotation is no longer on the classpath transitively after the upgrade. Removing the import fixes compilation.
2. **JACKSON_3** for COMPILE RedisCacheConfig.java (model call 4, attempt 1, US$0.09)
   - Files: `src/main/java/com/banking/config/RedisCacheConfig.java`
   - Why: Jackson 3 mappers are immutable; default typing moves to the builder with top-level `DefaultTyping`. The Redis serializer becomes Jackson 3's `GenericJacksonJsonRedisSerializer`.

## Errors left

17 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 6 | US$0.22 |
| fix | 12 | US$1.88 |
| report | 1 | US$0.02 |
| **Total** | **19** | **US$2.12** |

356788 input and 34682 output tokens.

---

Run `20261207-090235-74b5`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
