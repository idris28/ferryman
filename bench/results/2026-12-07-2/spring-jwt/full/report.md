# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.13 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The upgrade from Spring Boot 3.5.13 to 4.2.0 finished GREEN, and the run stopped because the build is green, with all 14 tests passing before and after. The recipe changed 4 files. One compile error needed a model fix in `GlobalExceptionHandlerController.java`: Boot 4 moved the servlet error classes to `org.springframework.boot.webmvc.error`. That fix changed the imports only, and no new starter was needed because the pom already has `spring-boot-starter-webmvc`. The most important check is `UserControllerTest.java`. TestGuard flagged that the recipe removes or changes the assertion `assertTrue(tokens.get("accessToken").asText().length() > 20, "Expected a JWT access token");`, so the passing test count may hide a weaker check on JWT access-token issuance.

Worth a second look:
- `GlobalExceptionHandlerController.java` is flagged as security-relevant and was changed by both the recipe and the model patch, so confirm its error-handling behaviour is unchanged beyond the import relocation.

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
   - Why: Boot 4 moved servlet error classes to `org.springframework.boot.webmvc.error`. The pom already has `spring-boot-starter-webmvc`, so no new starter is needed.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 1 | US$0.02 |
| fix | 1 | US$0.04 |
| report | 1 | US$0.01 |
| **Total** | **3** | **US$0.07** |

11574 input and 1305 output tokens.

---

Run `20261207-131918-2127`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
