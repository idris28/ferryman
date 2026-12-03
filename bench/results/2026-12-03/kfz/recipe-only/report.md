# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.8 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/de/eldecker/dhbw/spring/kfzkennzeichen/test/rest/RestMitEchterDatenbankTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/de/eldecker/dhbw/spring/kfzkennzeichen/test/rest/RestMitMockDatenbankTest.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 32 | 32 |
| Run / failures / errors / skipped | 32 / 0 / 0 / 0 | 32 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 6 | +20 -15 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/java/de/eldecker/dhbw/spring/kfzkennzeichen/model/UZKategorieEnum.java`
- `src/main/java/de/eldecker/dhbw/spring/kfzkennzeichen/rest/UnterscheidungszeichenRestController.java`
- `src/main/resources/application.properties`
- `src/test/java/de/eldecker/dhbw/spring/kfzkennzeichen/test/rest/RestMitEchterDatenbankTest.java`
- `src/test/java/de/eldecker/dhbw/spring/kfzkennzeichen/test/rest/RestMitMockDatenbankTest.java`

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261202-212653-e735`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
