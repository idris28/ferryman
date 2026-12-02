# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The run finished GREEN, upgrading Spring Boot from 3.5.6 to 4.2.0, and stopped because the build is green; all 3 tests passed both before and after the upgrade. The recipe changed 4 files. Three model patches then fixed Spring Security 7 compile errors in `SecurityConfig.java` and `SignedInUserAuthorizationManager.java`. The most important check is the matcher swap in `src/main/java/demo/SecurityConfig.java`, where `AntPathRequestMatcher` was replaced with `PathPatternRequestMatcher`. The patch says patterns, rule order and access rules are unchanged, but this file controls who can reach which paths, and only 3 tests cover the result.

Worth a second look:
- In `SignedInUserAuthorizationManager.java`, `authorize` now takes `Supplier<? extends Authentication>` so it overrides the Security 7 method again; confirm that the access logic inside it is untouched.
- The recipe changed `src/test/java/demo/SecurityRulesTest.java`, and TestGuard reports its assertions unchanged, so a diff check is enough to confirm the tests still check the same rules.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/main/java/demo/SecurityConfig.java`: recipe, patch (call 2, SPRING_SECURITY_7), patch (call 4, SPRING_SECURITY_7)
- `src/main/java/demo/SignedInUserAuthorizationManager.java`: recipe, patch (call 6, SPRING_SECURITY_7)
- `src/test/java/demo/SecurityRulesTest.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/demo/SecurityRulesTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 3 | 3 |
| Run / failures / errors / skipped | 3 / 0 / 0 / 0 | 3 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 4 | +21 -16 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: SPRING_SECURITY_7 (3 patches) | 2 | +6 -7 |

### Recipe

- `pom.xml`
- `src/main/java/demo/SecurityConfig.java`
- `src/main/java/demo/SignedInUserAuthorizationManager.java`
- `src/test/java/demo/SecurityRulesTest.java`

### Kept patches

1. **SPRING_SECURITY_7** for COMPILE SecurityConfig.java (model call 2, attempt 1, US$0.04)
   - Files: `src/main/java/demo/SecurityConfig.java`
   - Why: Security 7 removed AntPathRequestMatcher. PathPatternRequestMatcher keeps the same patterns, rule order and access rules, so access is not widened.
2. **SPRING_SECURITY_7** for COMPILE SecurityConfig.java (model call 4, attempt 1, US$0.02)
   - Files: `src/main/java/demo/SecurityConfig.java`
   - Why: Spring Security 7 removed the no-arg constructor and setUserDetailsService. The UserDetailsService is now passed to the constructor, so behaviour is unchanged.
3. **SPRING_SECURITY_7** for COMPILE SignedInUserAuthorizationManager.java (model call 6, attempt 1, US$0.02)
   - Files: `src/main/java/demo/SignedInUserAuthorizationManager.java`
   - Why: Security 7's `authorize` takes `Supplier<? extends Authentication>`. Matching that signature makes the method an override again; the access logic is unchanged.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.04 |
| fix | 3 | US$0.09 |
| **Total** | **6** | **US$0.13** |

16016 input and 3190 output tokens.

---

Run `20261202-164324-b2aa`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
