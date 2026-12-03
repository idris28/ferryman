# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (cost budget reached (US$2.696296 of US$3.00 spent)).

## Summary

This upgrade from Spring Boot 3.5.16 to 4.2.0 is PARTIAL: the run stopped when it reached its cost budget (US$2.70 of US$3.00 spent), with 17 of 60 tests erroring, compared with none before. The main change is the recipe's update of `pom.xml` and seven other files, plus two kept model fixes: a stale Checker Framework import was removed from `TransactionServiceImpl.java`, and `RedisCacheConfig.java` was moved to Jackson 3 (default typing set on the builder, `GenericJacksonJsonRedisSerializer` for Redis). The most important thing to check is the cause of the remaining errors. The model reports that Boot 4's `@WebMvcTest` no longer adds cache auto-configuration, so `@EnableCaching` fails in every slice test, including `UserControllerTest`, `TransactionControllerTest` and `AccountControllerTest`. Someone has to choose how to resolve that before this branch can go green.

Worth a second look:
- `JwtAuthenticationFilter.java` was changed by the recipe, and because it is security code, its diff deserves a careful read.
- `RedisCacheConfig.java` was changed by both the recipe and a model fix, so read its combined diff as one change.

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

- [ ] **TEST com.banking.security.JwtServiceTest#extractEmail_shouldReturnNullForNullToken**: model says a person must decide: Boot 4's `@WebMvcTest` no longer adds cache auto-config, so `@EnableCaching` fails in every slice test. Attempts 7/8 fixed JwtServiceTest, but User/Transaction/Account controller tests fail the same way. Their files aren't editable here. Options: (a) Move `@EnableCaching` into a separate `@Configuration` class. (b) Add `spring-boot-starter-cache-test` plus `@AutoConfigureCache` to every `@WebMvcTest`. (c) Add `@MockitoBean(types = CacheManager.class)` to each test.
- [ ] **TEST com.banking.controller.UserControllerTest#register_shouldReturnCreated**: no kept fix after 4 attempts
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
| Fix loop: JACKSON_3 (1 patch) | 1 | +10 -9 |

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
   - Why: Unused, accidentally auto-imported Checker Framework annotation. The package is no longer on the transitive classpath after the upgrade, so removing the import fixes compilation.
2. **JACKSON_3** for COMPILE RedisCacheConfig.java (model call 4, attempt 1, US$0.10)
   - Files: `src/main/java/com/banking/config/RedisCacheConfig.java`
   - Why: Jackson 3 mappers are immutable, so default typing moves to the builder and `DefaultTyping` is now top-level. The Redis serializer switches to `GenericJacksonJsonRedisSerializer`, the Jackson 3 version.

## Errors left

17 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 6 | US$0.19 |
| fix | 15 | US$2.51 |
| report | 1 | US$0.03 |
| **Total** | **22** | **US$2.73** |

465665 input and 43198 output tokens.

---

Run `20261203-092331-0e90`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
