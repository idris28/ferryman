# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/org/octri/messaging/sms/TwilioHelperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializerTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/octri/messaging/sms/TwilioSmsDeliveryStrategyTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/octri/test/messaging/TwilioTestUtils.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 46 | none |
| Run / failures / errors / skipped | 46 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 8 | +47 -48 |
| Project formatter (Stage 1b) | 0 | - |

### Recipe

- `pom.xml`
- `src/main/java/org/octri/messaging/sms/TwilioHelper.java`
- `src/main/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializer.java`
- `src/main/java/org/octri/messaging/sms/TwilioSmsDeliveryStrategy.java`
- `src/test/java/org/octri/messaging/sms/TwilioHelperTest.java`
- `src/test/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializerTest.java`
- `src/test/java/org/octri/messaging/sms/TwilioSmsDeliveryStrategyTest.java`
- `src/test/java/org/octri/test/messaging/TwilioTestUtils.java`

## Errors left

24 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261202-212737-e943`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
