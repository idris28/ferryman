# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This run ended PARTIAL on the upgrade from Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4`. It stopped because every remaining error was either blocked or reported, and 81 errors are still left, so the post-upgrade test suite never ran (56 tests passed before the upgrade). The main change is the recipe's rewrite of 9 files (66 lines added, 44 deleted), plus one kept fix in `pom.xml`. That fix sets `useJakartaEe` because openapi-generator 7.16.0 ignores `useSpringBoot4` and falls back to javax, which broke compilation of `FundCollection.java`. The most important thing to check is the blocked error at `ModEbsconetSpringConfiguration.java:12`. The library's `JsonNullableModule` is a Jackson 2 module and doesn't fit the Jackson 3 `JacksonModule` bean type, so a person has to choose how to bridge, upgrade or replace it before the build can compile.

Worth a second look:
- Two blocked errors are logged only as "OTHER" with no project file to edit, so they may need a rerun with `--allow-build-edits` before anyone can tell what they are.
- `pom.xml` was changed by both the recipe and the model's patch, so read the two edits together.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe, patch (call 4, BUILD_CONFIG)

### Test file

Check that every test still checks what it did before.

- `src/test/java/org/folio/ebsconet/TestUtils.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/folio/ebsconet/service/NotesServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/folio/ebsconet/service/OrdersServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **OTHER **: no project file to edit for this error (some files need --allow-build-edits)
- [ ] **COMPILE ModEbsconetSpringConfiguration.java:12**: JACKSON2_ONLY_LIBRARY needs a person to decide: Library's JsonNullableModule is a Jackson 2 module, incompatible with Jackson 3 JacksonModule bean type.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 56 | none |
| Run / failures / errors / skipped | 56 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 9 | +66 -44 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: BUILD_CONFIG (1 patch) | 1 | +1 -0 |

### Recipe

- `pom.xml`
- `src/main/java/org/folio/ebsconet/ModEbscoNetApplication.java`
- `src/main/java/org/folio/ebsconet/client/NoteTypeClient.java`
- `src/main/java/org/folio/ebsconet/config/ModEbsconetSpringConfiguration.java`
- `src/main/java/org/folio/ebsconet/service/NotesService.java`
- `src/main/resources/application.yaml`
- `src/test/java/org/folio/ebsconet/TestUtils.java`
- `src/test/java/org/folio/ebsconet/service/NotesServiceTest.java`
- `src/test/java/org/folio/ebsconet/service/OrdersServiceTest.java`

### Kept patches

1. **BUILD_CONFIG** for COMPILE FundCollection.java (model call 4, attempt 1, US$0.06)
   - Files: `pom.xml`
   - Why: openapi-generator 7.16.0 ignores `useSpringBoot4` and falls back to javax, so `useJakartaEe` makes it generate `jakarta.validation` and `jakarta.annotation` imports.

## Errors left

81 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 4 | US$0.07 |
| fix | 1 | US$0.06 |
| report | 1 | US$0.02 |
| **Total** | **6** | **US$0.14** |

27059 input and 1705 output tokens.

---

Run `20261207-132540-c04b`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
