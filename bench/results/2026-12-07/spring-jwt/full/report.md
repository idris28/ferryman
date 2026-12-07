# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.13 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The upgrade from Spring Boot 3.5.13 to 4.2.0 finished GREEN, stopping because the build is green, and all 14 tests that passed before still pass afterwards. Most of the work came from the recipe, which changed 4 files. The only model-written fix was a two-line import change in `GlobalExceptionHandlerController.java`, because Boot 4 moved the servlet error classes to `org.springframework.boot.webmvc.error`, a module the existing spring-boot-starter-webmvc already supplies. The most important thing to check is `UserControllerTest.java`: TestGuard flagged that the recipe removed or changed the check `assertTrue(tokens.get("accessToken").asText().length() > 20, "Expected a JWT access token")`. That means a passing test suite may no longer confirm that a real JWT access token is returned.

Worth a second look:
- `GlobalExceptionHandlerController.java` is flagged as security-relevant and was changed by both the recipe and the patch, so confirm that error handling still behaves as intended.
- `pom.xml` was changed by the recipe and should be checked for dependency and version correctness.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/murraco/exception/GlobalExceptionHandlerController.java`: recipe, patch (call 2, MODULE_RELOCATION)

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/murraco/controller/UserControllerTest.java`: recipe; TestGuard: removes or changes a check: assertTrue(tokens.get("accessToken").asText().length() > 20, "Expected a JWT access token");

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 14 | 14 |
| Run / failures / errors / skipped | 14 / 0 / 0 / 0 | 14 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 4 | +49 -27 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: MODULE_RELOCATION (1 patch) | 1 | +2 -2 |

### Recipe

- `pom.xml`
- `src/main/java/murraco/exception/CustomException.java`
- `src/main/java/murraco/exception/GlobalExceptionHandlerController.java`
- `src/test/java/murraco/controller/UserControllerTest.java`

### Kept patches

1. **MODULE_RELOCATION** for COMPILE GlobalExceptionHandlerController.java (model call 2, attempt 1, US$0.04)
   - Files: `src/main/java/murraco/exception/GlobalExceptionHandlerController.java`
   - Why: Boot 4 moved servlet error classes to `org.springframework.boot.webmvc.error`. The existing spring-boot-starter-webmvc already provides that module, so the pom needs no change.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 1 | US$0.02 |
| fix | 1 | US$0.04 |
| report | 1 | US$0.01 |
| **Total** | **3** | **US$0.07** |

11576 input and 1235 output tokens.

---

Run `20261206-224441-ef57`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
