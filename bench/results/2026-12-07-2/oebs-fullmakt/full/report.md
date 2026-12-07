# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The upgrade from Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` finished GREEN, and the run stopped because the build is green: all 42 tests pass, the same as before the upgrade, with no blocked items. The upgrade recipe changed 8 files, including `pom.xml`, and four model-written patches fixed the remaining compile errors for Jackson 3 and Spring Framework 7. In `JacksonConfig.java`, `Jackson2ObjectMapperBuilderCustomizer` became `JsonMapperBuilderCustomizer`. `HttpLoggingFilter.java` was adapted to the removed single-argument constructor and to `HttpHeaders` no longer being a `MultiValueMap`. The most important thing to check is that `HttpLoggingFilter` and `HttpLoggingFilterTest.java` now pass `Integer.MAX_VALUE` as the request-body cache limit, because that keeps the old unlimited caching on purpose rather than adding a bound.

Worth a second look:
- `HttpLoggingFilterTest.java` is a test file edited by a patch (call 8), so confirm that only the constructor argument changed and the assertions did not.
- In `JacksonConfig.java`, confirm that the `disable` and `defaultTimeZone` calls on the Jackson 3 builder carry over every setting the old customizer applied.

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
   - Why: Spring Boot 4 drops `Jackson2ObjectMapperBuilderCustomizer`; `JsonMapperBuilderCustomizer` keeps the same settings through the Jackson 3 builder's `disable` and `defaultTimeZone` methods.
2. **SPRING_FRAMEWORK_7** for COMPILE HttpLoggingFilter.java (model call 4, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilter.java`
   - Why: Spring Framework 7 removed the single-argument constructor. Passing `Integer.MAX_VALUE` as the cache limit keeps the old unlimited request-body caching.
3. **SPRING_FRAMEWORK_7** for COMPILE HttpLoggingFilter.java (model call 6, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilter.java`
   - Why: In Spring Framework 7, HttpHeaders is no longer a MultiValueMap. headerSet() returns the same header name-to-values entries.
4. **SPRING_FRAMEWORK_7** for COMPILE HttpLoggingFilterTest.java (model call 8, attempt 1, US$0.07)
   - Files: `src/test/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilterTest.java`
   - Why: Spring Framework 7 removed the single-argument constructor. `Integer.MAX_VALUE` keeps unlimited caching and matches the filter's own limit; the assertions are unchanged.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 4 | US$0.06 |
| fix | 4 | US$0.20 |
| report | 1 | US$0.02 |
| **Total** | **9** | **US$0.28** |

51557 input and 3751 output tokens.

---

Run `20261207-132035-b2a4`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
