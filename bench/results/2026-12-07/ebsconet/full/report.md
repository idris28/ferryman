# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

The upgrade from Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` is PARTIAL: the run stopped because every remaining error is blocked or reported, with 81 errors left and no test run after the upgrade (56 tests passed before). The recipe changed 9 files, and one model fix was kept in `pom.xml`: adding `useJakartaEe` to the openapi-generator 7.16.0 configuration, because that version ignores `useSpringBoot4` and was still generating `javax` code such as `FundCollection.java`. The most important check is the blocked compile error at `ModEbsconetSpringConfiguration.java:12`, where jackson-databind-nullable's `JsonNullableModule` is a Jackson 2 module that cannot convert to a Jackson 3 `JacksonModule`. A person has to choose how to handle that library before the build can compile, and the tests cannot confirm anything until it does.

Worth a second look:
- `pom.xml` was changed by both the recipe and the model's patch (call 4), so read the combined diff together.
- Two blocked errors are recorded only as "OTHER" with no detail, because there was no project file the run could edit without `--allow-build-edits`.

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
- [ ] **COMPILE ModEbsconetSpringConfiguration.java:12**: JACKSON2_ONLY_LIBRARY needs a person to decide: The jackson-databind-nullable JsonNullableModule is a Jackson 2 Module and cannot convert to Jackson 3 JacksonModule.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library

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
   - Why: openapi-generator 7.16.0 ignores `useSpringBoot4`, so it generates `javax` code. Adding `useJakartaEe` makes it generate `jakarta.validation` and `jakarta.annotation` imports.

## Errors left

81 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 4 | US$0.07 |
| fix | 1 | US$0.06 |
| report | 1 | US$0.02 |
| **Total** | **6** | **US$0.15** |

27071 input and 1934 output tokens.

---

Run `20261207-090244-ea56`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
