# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.6 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/org/folio/ebsconet/TestUtils.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/folio/ebsconet/service/NotesServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/folio/ebsconet/service/OrdersServiceTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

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

## Errors left

180 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261202-212942-f473`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
