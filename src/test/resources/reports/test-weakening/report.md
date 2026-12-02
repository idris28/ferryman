# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

_Summary not available: no summary was recorded for this run_

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

## Decisions for you

- [ ] **TEST PlatformTest.java:24**: model says a person must decide: This guard test pins the certified Spring Boot major version, and only changing what it checks would make it pass. Overriding `app.platform.supported-major` through annotation properties counts as that. A person must choose:
  1. Certify Boot 4 and update `supported-major` to 4 in test config.
  2. Retire the guard test.
  3. Roll back the upgrade.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 1 | 1 |
| Run / failures / errors / skipped | 1 / 0 / 0 / 0 | 1 / 1 / 0 / 0 |

**1 test fails after the upgrade.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 1 | +2 -2 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: JACKSON_3 (1 patch) | 1 | +4 -3 |

### Recipe

- `pom.xml`

### Kept patches

1. **JACKSON_3** for COMPILE JacksonConfig.java (model call 2, attempt 1, US$0.05)
   - Files: `src/main/java/demo/JacksonConfig.java`
   - Why: Boot 4 moved Jackson auto-config to org.springframework.boot.jackson.autoconfigure; JsonMapperBuilderCustomizer with changeDefaultPropertyInclusion keeps the Jackson 2 NON_NULL value and content behaviour.

## Errors left

1 error is still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 2 | US$0.02 |
| fix | 2 | US$0.06 |
| **Total** | **4** | **US$0.09** |

9884 input and 2310 output tokens.

---

Run `20261202-161001-209e`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
