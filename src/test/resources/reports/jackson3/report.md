# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

**Outcome: GREEN.** The upgrade from Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` stopped because the build is green: 2 of 2 tests passed before and after, with 0 errors left.

**What changed**
- **recipe:** 5 files (+17/−13): `pom.xml`, `src/main/java/demo/JacksonConfig.java`, `src/main/java/demo/MoneySerializer.java`, `src/main/java/demo/OrderJsonService.java`, `src/test/java/demo/OrderControllerTest.java`
- **formatter:** 0 files
- **JACKSON_3:** 1 file (+5/−3), `src/main/java/demo/JacksonConfig.java`. This fixed a compile error. Boot 4 replaces `Jackson2ObjectMapperBuilderCustomizer` with `JsonMapperBuilderCustomizer` (`org.springframework.boot.jackson.autoconfigure`). NON_NULL inclusion is kept via `changeDefaultPropertyInclusion`. It took 1 attempt and cost $0.0469.

Total model use was 2 calls costing $0.057.

**Decisions to make**
- [ ] Confirm that the `JsonMapperBuilderCustomizer` rewrite in `JacksonConfig.java` serializes the same way as before, including NON_NULL inclusion. The run data does not show whether the 2 tests cover this.
- [ ] Decide whether 2 tests give enough coverage of the JSON changes in `MoneySerializer.java` and `OrderJsonService.java` to merge.
- [ ] Accept or revise the recipe's edits to `src/test/java/demo/OrderControllerTest.java`.

**Environment issues:** None reported.

**Look closely at**
- `pom.xml` (changed by recipe): check the dependency and version changes for the Boot 4.2.0 upgrade.
- `src/test/java/demo/OrderControllerTest.java` (changed by recipe): a passing test that was modified during the upgrade may have been changed in what it asserts. Make sure it still checks the original behaviour.
- No security-related changes were reported.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/demo/OrderControllerTest.java`: recipe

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

Run `20261202-160911-0e60`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
