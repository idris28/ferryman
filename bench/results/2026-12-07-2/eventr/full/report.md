# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.9 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This upgrade from Spring Boot 3.5.9 to 4.2.0 ended PARTIAL: the run stopped because every remaining error is blocked or reported, three errors are still left, and the test suite was not run afterwards (104 tests passed before). Most of the work came from the recipe, which changed 7 files including `pom.xml`. Two compile fixes were also kept in `FixtureDataLoader.kt`. The first makes the `CommandLineRunner.run` override take non-null `vararg String` to match Boot 4's JSpecify annotations. The second builds the tag lists by index, because Jackson 3's `JsonNode` no longer maps to a list of strings. The most important thing to check is `UserFixtureTest.kt:46`, which still fails to compile and needs the blocked change applied by hand. Until it and the other remaining errors are fixed, nothing on `ferryman/boot4` has been verified by tests.

Worth a second look:
- The Jackson 3 fix in `FixtureDataLoader.kt` took two attempts and touches both tag lines (94 and 181), so confirm both produce the same list as before.
- The recipe edited `FileUploadControllerTest.kt` and `application-test.yml`, and no test run has exercised those changes yet.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/kotlin/com/eventr/config/UserFixtureTest.kt`: recipe
- `src/test/kotlin/com/eventr/controller/FileUploadControllerTest.kt`: recipe
- `src/test/resources/application-test.yml`: recipe

## Decisions for you

- [ ] **COMPILE UserFixtureTest.kt:46**: Kotlin test file needs a change; Ferryman can't verify Kotlin tests yet. Option: apply this change by hand: --- a/src/test/kotlin/com/eventr/config/UserFixtureTest.kt +++ b/src/test/kotlin/com/eventr/config/UserFixtureTest.kt @@ -42,7 +42,7 @@ class UserFixtureTest { assert(users.size() >= 3) { "Should have at least 3 test users" } // Verify required users exist +        val userEmails: Set<String> = users.map { it["email"].asString() }.toSet() assert(userEmails.contains("admin@eventr.dev")) { "Should have admin user" } assert(userEmails.contains("organizer@eventr.dev")) { "Should have organizer user" } assert(userEmails.contains("user@eventr.dev")) { "Should have regular user" }
  1. val userEmails = users.map { it["email"].asString() }.toSet()

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 104 | none |
| Run / failures / errors / skipped | 104 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 7 | +137 -143 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: UNKNOWN (1 patch) | 1 | +1 -1 |
| Fix loop: JACKSON_3 (1 patch) | 1 | +2 -2 |

### Recipe

- `pom.xml`
- `src/main/kotlin/com/eventr/config/FixtureDataLoader.kt`
- `src/main/kotlin/com/eventr/controller/FileUploadController.kt`
- `src/main/resources/application-prod.properties`
- `src/test/kotlin/com/eventr/config/UserFixtureTest.kt`
- `src/test/kotlin/com/eventr/controller/FileUploadControllerTest.kt`
- `src/test/resources/application-test.yml`

### Kept patches

1. **UNKNOWN** for COMPILE FixtureDataLoader.kt (model call 2, attempt 1, US$0.05)
   - Files: `src/main/kotlin/com/eventr/config/FixtureDataLoader.kt`
   - Why: Spring Boot 4 adds JSpecify null-safety annotations, so `CommandLineRunner.run` now takes non-null `vararg String`. The Kotlin override must match that signature.
2. **JACKSON_3** for COMPILE FixtureDataLoader.kt (model call 5, attempt 2, US$0.11)
   - Files: `src/main/kotlin/com/eventr/config/FixtureDataLoader.kt`
   - Why: In Jackson 3, `map` on `JsonNode` no longer yields a list of strings. Build the list by index on both tag lines (94 and 181).

## Errors left

3 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.07 |
| fix | 4 | US$0.45 |
| report | 1 | US$0.02 |
| **Total** | **8** | **US$0.54** |

79092 input and 11046 output tokens.

---

Run `20261207-143546-2cd6`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
