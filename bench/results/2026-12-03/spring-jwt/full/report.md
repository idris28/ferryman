# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.13 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

This upgrade from Spring Boot 3.5.13 to 4.2.0 finished GREEN and stopped because the build is green, with all 14 tests passing both before and after. Most of the change came from the recipe across 4 files. Beyond that, one model-written patch in `GlobalExceptionHandlerController.java` updated its imports to `org.springframework.boot.webmvc.error`, where Boot 4 moved the servlet error classes. That package is already provided by the existing `spring-boot-starter-webmvc`, so `pom.xml` needed no extra dependency for it. The most important check is `src/test/java/murraco/controller/UserControllerTest.java`. TestGuard flagged that the recipe removed or changed the assertion `assertTrue(tokens.get("accessToken").asText().length() > 20, "Expected a JWT access token");`, so the passing test count may now hide weaker coverage of token issuance.

Worth a second look:
- `GlobalExceptionHandlerController.java` is flagged as security-relevant and was changed by both the recipe and the patch, so confirm its error handling still behaves as before.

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
   - Why: Boot 4 moved the servlet error classes to `org.springframework.boot.webmvc.error` (spring-boot-webmvc). The existing `spring-boot-starter-webmvc` already provides them, so pom.xml is unchanged.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 1 | US$0.01 |
| fix | 1 | US$0.04 |
| report | 1 | US$0.01 |
| **Total** | **3** | **US$0.07** |

10572 input and 1298 output tokens.

---

Run `20261202-224833-061b`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
