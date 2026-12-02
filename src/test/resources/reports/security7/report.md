# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

**Outcome:** GREEN. The upgrade from Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` ends with 0 compile errors, and 3/3 tests pass, the same as before the upgrade.

**What changed**
- **recipe:** 4 files (+21/−16): `pom.xml`, `SecurityConfig.java`, `SignedInUserAuthorizationManager.java`, `SecurityRulesTest.java`
- **formatter:** no changes
- **SPRING_SECURITY_7:** 3 patches across 2 files:
  - `SecurityConfig.java` (+4/−4): replaced the removed `AntPathRequestMatcher` with `PathPatternRequestMatcher`.
  - `SecurityConfig.java` (+1/−2): the `UserDetailsService` is now passed to the constructor, since the no-arg constructor and `setUserDetailsService` were removed.
  - `SignedInUserAuthorizationManager.java` (+1/−1): the `authorize` signature now takes `Supplier<? extends Authentication>`.

**Decisions for you**
- [ ] Confirm that `PathPatternRequestMatcher` matches the same requests as the old `AntPathRequestMatcher` patterns. The patch claims access is not widened. The suite has only 3 tests, so this has not been tested.
- [ ] Confirm that the recipe's edits to `SecurityRulesTest.java` keep the original assertions intact.
- [ ] Approve the dependency changes in `pom.xml`.

**Environment issues:** None found.

**Look closely at**
- **`SecurityConfig.java`** (security): changed by the recipe plus patches 2 and 4. It defines request matching and authentication wiring.
- **`SignedInUserAuthorizationManager.java`** (security): changed by the recipe plus patch 6. This is access-decision logic.
- **`SecurityRulesTest.java`** (security, test file): changed by the recipe. A modified test could hide a behaviour change. Check that it still tests the same rules.
- **`pom.xml`**: changed by the recipe. Check the version bumps and any added or removed dependencies.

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

- `src/test/java/demo/SecurityRulesTest.java`: recipe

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

Run `20261202-160936-4508`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
