# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The upgrade from Spring Boot 3.5.9 to 4.2.0 is GREEN: the run stopped because the build is green, and all 42 tests pass both before and after with no failures, errors or skips. Most of the change came from the recipe across 8 files, including `pom.xml`. Four model-written patches then fixed the remaining compile errors: `JacksonConfig.java` moved from `Jackson2ObjectMapperBuilderCustomizer` to the Jackson 3 `JsonMapperBuilderCustomizer`, and `HttpLoggingFilter.java` was adapted to Spring Framework 7's removed single-argument constructor and to `HttpHeaders` no longer being a `MultiValueMap`. The most important thing to check is `HttpLoggingFilterTest.java`, because a patch changed this test file itself. Confirm that passing `Integer.MAX_VALUE` as the cache limit only restores the old unlimited request-body caching and that the assertions are unchanged as stated, so the green result isn't coming from a weakened test.

Worth a second look:
- In `JacksonConfig.java`, check that the feature and time zone settings carried over exactly to the Jackson 3 builder methods.
- Keeping request-body caching unlimited with `Integer.MAX_VALUE` in `HttpLoggingFilter.java` preserves the old behaviour, but you may want to decide whether a real limit is now preferable.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilterTest.java`: patch (call 8, SPRING_FRAMEWORK_7)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 42 | 42 |
| Run / failures / errors / skipped | 42 / 0 / 0 / 0 | 42 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 8 | +42 -14 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: JACKSON_3 (1 patch) | 1 | +4 -4 |
| Fix loop: SPRING_FRAMEWORK_7 (3 patches) | 2 | +3 -3 |

### Recipe

- `pom.xml`
- `src/main/java/no/nav/oebs/fullmakt/config/FullmaktSwagger.java`
- `src/main/java/no/nav/oebs/fullmakt/config/JacksonConfig.java`
- `src/main/java/no/nav/oebs/fullmakt/exception/JsonMappingException.java`
- `src/main/java/no/nav/oebs/fullmakt/exception/PlsqlException.java`
- `src/main/java/no/nav/oebs/fullmakt/exception/TechnicalPlsqlException.java`
- `src/main/java/no/nav/oebs/fullmakt/exception/UgyldigInputException.java`
- `src/main/java/no/nav/oebs/fullmakt/service/FullmaktService.java`

### Kept patches

1. **JACKSON_3** for COMPILE JacksonConfig.java (model call 2, attempt 1, US$0.05)
   - Files: `src/main/java/no/nav/oebs/fullmakt/config/JacksonConfig.java`
   - Why: Boot 4 replaces Jackson2ObjectMapperBuilderCustomizer with JsonMapperBuilderCustomizer; the same feature and time zone settings now go through the Jackson 3 builder methods.
2. **SPRING_FRAMEWORK_7** for COMPILE HttpLoggingFilter.java (model call 4, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilter.java`
   - Why: Spring Framework 7 removed the single-argument constructor. Passing Integer.MAX_VALUE as the cache limit keeps the old unlimited request-body caching.
3. **SPRING_FRAMEWORK_7** for COMPILE HttpLoggingFilter.java (model call 6, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilter.java`
   - Why: Spring Framework 7 HttpHeaders is no longer a MultiValueMap. headerSet() returns the same name-to-values entries for iteration.
4. **SPRING_FRAMEWORK_7** for COMPILE HttpLoggingFilterTest.java (model call 8, attempt 1, US$0.06)
   - Files: `src/test/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilterTest.java`
   - Why: Spring Framework 7 removed the single-arg constructor; Integer.MAX_VALUE keeps unlimited caching, matching HttpLoggingFilter's own usage. Assertions unchanged.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 4 | US$0.06 |
| fix | 4 | US$0.19 |
| report | 1 | US$0.02 |
| **Total** | **9** | **US$0.28** |

51489 input and 3491 output tokens.

---

Run `20261206-224557-59ab`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
