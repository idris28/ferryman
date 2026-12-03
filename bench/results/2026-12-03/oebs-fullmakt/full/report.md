# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The upgrade from Spring Boot 3.5.9 to 4.2.0 finished GREEN on branch `ferryman/boot4`, and the run stopped because the build is green. All 42 tests pass, the same 42 that passed before. Most of the change came from the recipe, which touched 8 files including `pom.xml`. On top of that, four model-written patches fixed compile errors. `JacksonConfig.java` moves from `Jackson2ObjectMapperBuilderCustomizer` to the Jackson 3 `JsonMapperBuilderCustomizer`. `HttpLoggingFilter.java` is adapted to Spring Framework 7: it passes `Integer.MAX_VALUE` to the request-caching constructor and uses `headerSet()` instead of `entrySet()` on `HttpHeaders`. The main thing to check is the `Integer.MAX_VALUE` change in `HttpLoggingFilter.java`. It keeps request-body caching unlimited, and the same value was also written into `HttpLoggingFilterTest.java`. A passing test therefore only shows that the test and the filter agree, not that unlimited caching is the right behaviour.

Worth a second look:
- The `JacksonConfig.java` rewrite uses the Jackson 3 builder methods `disable()` and `defaultTimeZone()`, so check that the serialization settings match the old configuration, since the run data doesn't show whether tests cover them.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilterTest.java`: patch (call 8, UNKNOWN)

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
| Fix loop: UNKNOWN (3 patches) | 2 | +3 -3 |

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
   - Why: Boot 4 replaces Jackson2ObjectMapperBuilderCustomizer with JsonMapperBuilderCustomizer; it uses the Jackson 3 builder methods disable() and defaultTimeZone().
2. **UNKNOWN** for COMPILE HttpLoggingFilter.java (model call 4, attempt 1, US$0.05)
   - Files: `src/main/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilter.java`
   - Why: Spring Framework 7 removed the single-argument constructor. Passing Integer.MAX_VALUE keeps the old behaviour of caching request bodies without a size limit.
3. **UNKNOWN** for COMPILE HttpLoggingFilter.java (model call 6, attempt 1, US$0.04)
   - Files: `src/main/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilter.java`
   - Why: In Spring Framework 7, HttpHeaders is no longer a MultiValueMap and has no entrySet(). headerSet() returns the same header entries instead.
4. **UNKNOWN** for COMPILE HttpLoggingFilterTest.java (model call 8, attempt 1, US$0.06)
   - Files: `src/test/java/no/nav/oebs/fullmakt/config/common/logging/HttpLoggingFilterTest.java`
   - Why: Spring Framework 7 removed the single-argument constructor. `Integer.MAX_VALUE` keeps the old unlimited caching and matches the production filter.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 4 | US$0.05 |
| fix | 4 | US$0.20 |
| report | 1 | US$0.02 |
| **Total** | **9** | **US$0.27** |

43709 input and 4625 output tokens.

---

Run `20261202-224926-105d`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
