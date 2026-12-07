# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.8 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/com/syedhisham41/cron_validator/Controller/CronControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 91 | none |
| Run / failures / errors / skipped | 91 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 5 | +11 -8 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/java/com/syedhisham41/cron_validator/Controller/CronController.java`
- `src/main/java/com/syedhisham41/cron_validator/Events/Config/RabbitConfig.java`
- `src/main/java/com/syedhisham41/cron_validator/Events/Consumer/RequestEventConsumer.java`
- `src/test/java/com/syedhisham41/cron_validator/Controller/CronControllerTests.java`

## Errors left

8 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261206-224417-4231`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
