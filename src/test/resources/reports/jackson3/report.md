# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The upgrade from Spring Boot 3.5.6 to 4.2.0 finished GREEN, and the run stopped because the build is green, with the same 2 tests passing before and after. Most of the change came from the recipe, which edited 5 files, including `pom.xml`, `JacksonConfig.java`, `MoneySerializer.java`, `OrderJsonService.java` and `OrderControllerTest.java`. One fix was written by the model: `JacksonConfig.java` now uses `JsonMapperBuilderCustomizer` (from `org.springframework.boot.jackson.autoconfigure`) in place of `Jackson2ObjectMapperBuilderCustomizer`, and keeps NON_NULL inclusion through `changeDefaultPropertyInclusion`. The main thing to check is the JSON output after the move to Jackson 3. The suite has only 2 tests, so it may not cover null-field inclusion or the serialization in `MoneySerializer.java` and `OrderJsonService.java`.

Worth a second look:
- Check the dependency changes in `pom.xml`, which the recipe rewrote.
- The recipe changed `src/test/java/demo/OrderControllerTest.java`, though TestGuard confirmed its assertions are unchanged.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/demo/OrderControllerTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 2 | 2 |
| Run / failures / errors / skipped | 2 / 0 / 0 / 0 | 2 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 5 | +17 -13 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: JACKSON_3 (1 patch) | 1 | +5 -3 |

### Recipe

- `pom.xml`
- `src/main/java/demo/JacksonConfig.java`
- `src/main/java/demo/MoneySerializer.java`
- `src/main/java/demo/OrderJsonService.java`
- `src/test/java/demo/OrderControllerTest.java`

### Kept patches

1. **JACKSON_3** for COMPILE JacksonConfig.java (model call 2, attempt 1, US$0.05)
   - Files: `src/main/java/demo/JacksonConfig.java`
   - Why: Boot 4 replaces Jackson2ObjectMapperBuilderCustomizer with JsonMapperBuilderCustomizer (org.springframework.boot.jackson.autoconfigure); NON_NULL inclusion is kept via changeDefaultPropertyInclusion.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 1 | US$0.01 |
| fix | 1 | US$0.05 |
| **Total** | **2** | **US$0.06** |

6079 input and 1637 output tokens.

---

Run `20261202-164258-fc3d`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
