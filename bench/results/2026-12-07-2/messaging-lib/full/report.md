# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

**PARTIAL:** the upgrade from Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` stopped with 6 compile errors left, because every remaining error is either blocked or reported. The recipe moved 8 files, including `pom.xml`, to Jackson 3. However, the Twilio SDK's `Message.fromJson` only accepts a Jackson 2 `ObjectMapper`, so the kept patches put `TwilioPhoneNumberDeserializer`, `TwilioHelper`, `TwilioSmsDeliveryStrategy` and `TwilioPhoneNumberDeserializerTest` back on the Jackson 2 API that Twilio brings in transitively. The most important thing to check is whether you accept that approach, since it leaves the Twilio code depending on a Jackson 2 that isn't declared directly. That choice is also what the blocked items ask a person to decide, alongside upgrading or replacing the Twilio SDK. The tests did not run after the upgrade (46 passed before), so nothing about runtime behaviour has been verified.

Worth a second look:
- `TwilioHelperTest.java` and `TwilioTestUtils.java` still carry the recipe's Jackson 3 rewrites and appear among the blocked errors, so the test sources do not compile yet.
- The model spent US$1.01 over 26 calls, and some blocked reasons conflict with the kept patches by calling `TwilioPhoneNumberDeserializer` read-only.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `src/test/java/org/octri/messaging/sms/TwilioHelperTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializerTest.java`: recipe; assertions unchanged (checked by TestGuard), patch (call 23, JACKSON_3)
- `src/test/java/org/octri/messaging/sms/TwilioSmsDeliveryStrategyTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/octri/test/messaging/TwilioTestUtils.java`: recipe; assertions unchanged (checked by TestGuard)

## Decisions for you

- [ ] **COMPILE TwilioHelper.java:10**: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe rewrote Twilio helper to Jackson 3, but Twilio SDK only uses Jackson 2. Jackson 3 is absent.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library
- [ ] **COMPILE TwilioHelper.java:12**: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe rewrote Twilio helper imports to Jackson 3; Twilio SDK only provides Jackson 2, so tools.jackson is missing.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library
- [ ] **COMPILE TwilioHelper.java:13**: model says a person must decide: Twilio SDK 12.x's `Message.fromJson` needs a Jackson 2 `com.fasterxml` `ObjectMapper`. The recipe moved `TwilioHelper` and the read-only `TwilioPhoneNumberDeserializer` to Jackson 3, which Twilio can't use. Options:
  1. Allow editing the deserializer and revert both files to Jackson 2 (Twilio already pulls it in).
  2. Upgrade Twilio once it supports Jackson 3.
  3. Add a Jackson 2/3 adapter layer.
- [ ] **COMPILE TwilioHelper.java:14**: model says a person must decide: Twilio SDK 12.x's `Message.fromJson` takes a Jackson 2 `com.fasterxml...ObjectMapper`, so the Jackson 3 migration here cannot compile. Fixing it also needs edits to `TwilioPhoneNumberDeserializer`, which is read-only. Options:
  1. Revert `TwilioHelper` and the deserializer to Jackson 2, which Twilio already brings in.
  2. Upgrade to a Twilio SDK that supports Jackson 3, if one exists.
- [ ] **COMPILE TwilioHelper.java:27**: JACKSON2_ONLY_LIBRARY needs a person to decide: ObjectMapper is unresolved in a Twilio helper; the Twilio SDK needs a Jackson 2 ObjectMapper, not Jackson 3.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library
- [ ] **COMPILE TwilioPhoneNumberDeserializer.java:14**: model says a person must decide: The Twilio SDK's `Message.fromJson` only accepts a Jackson 2 `com.fasterxml` `ObjectMapper`, which attempt 9 showed. This deserializer, and `TwilioHelper` (not editable here), must stay on Jackson 2. Options:
  1. Revert both files to Twilio's transitive Jackson 2 `com.fasterxml` imports.
  2. Replace `Message.fromJson` with custom Jackson 3 parsing.
  3. Wait for a Jackson 3-compatible Twilio SDK.
- [ ] **COMPILE TwilioPhoneNumberDeserializer.java:15**: JACKSON2_ONLY_LIBRARY needs a person to decide: Twilio PhoneNumber deserializer rewritten to Jackson 3; Twilio SDK uses Jackson 2 types.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library
- [ ] **COMPILE TwilioPhoneNumberDeserializer.java:25**: JACKSON2_ONLY_LIBRARY needs a person to decide: Deserializer for Twilio PhoneNumber, used with Twilio's Jackson 2 Message.fromJson; StdDeserializer is unresolved after the Jackson migration.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library
- [ ] **COMPILE TwilioSmsDeliveryStrategy.java:10**: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe rewrote the JacksonException import to Jackson 3, but the Twilio SDK still throws Jackson 2 exceptions.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library
- [ ] **COMPILE TwilioHelperTest.java:28**: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe rewrote the ObjectMapper import to Jackson 3 in a Twilio test; Twilio needs Jackson 2 and Jackson 3 is absent.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library
- [ ] **COMPILE TwilioTestUtils.java:10**: JACKSON2_ONLY_LIBRARY needs a person to decide: Recipe moved Twilio test helper imports to Jackson 3; Twilio's Message.fromJson needs a Jackson 2 ObjectMapper.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library
- [ ] **COMPILE TwilioTestUtils.java:15**: JACKSON2_ONLY_LIBRARY needs a person to decide: ObjectMapper partially rewritten to Jackson 3 in Twilio test utility; Twilio Message.fromJson needs Jackson 2 ObjectMapper.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library
- [ ] **COMPILE TwilioTestUtils.java:15**: JACKSON2_ONLY_LIBRARY needs a person to decide: The recipe rewrote the Twilio test mapper to Jackson 3, but Twilio's Message.fromJson needs a Jackson 2 ObjectMapper.. Options: keep Jackson 2 for this call site: build the library's input with a Jackson 2 `ObjectMapper` (the library brings; Jackson 2 itself) and convert its result back to Jackson 3, for example through a JSON string; move to a release of the library that supports Jackson 3, if there is one; replace the library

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
| Fix loop: JACKSON_3 (4 patches) | 4 | +26 -26 |

### Recipe

- `pom.xml`
- `src/main/java/org/octri/messaging/sms/TwilioHelper.java`
- `src/main/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializer.java`
- `src/main/java/org/octri/messaging/sms/TwilioSmsDeliveryStrategy.java`
- `src/test/java/org/octri/messaging/sms/TwilioHelperTest.java`
- `src/test/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializerTest.java`
- `src/test/java/org/octri/messaging/sms/TwilioSmsDeliveryStrategyTest.java`
- `src/test/java/org/octri/test/messaging/TwilioTestUtils.java`

### Kept patches

1. **JACKSON_3** for COMPILE TwilioPhoneNumberDeserializer.java (model call 15, attempt 2, US$0.08)
   - Files: `src/main/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializer.java`
   - Why: Twilio SDK's `Message.fromJson` requires a Jackson 2 `ObjectMapper`. This deserializer plugs into that mapper, so it must use Twilio's bundled Jackson 2 API.
2. **JACKSON_3** for COMPILE TwilioHelper.java (model call 17, attempt 1, US$0.09)
   - Files: `src/main/java/org/octri/messaging/sms/TwilioHelper.java`
   - Why: Twilio's `Message.fromJson` requires a Jackson 2 `ObjectMapper`, and `TwilioPhoneNumberDeserializer` is Jackson 2. So this Twilio-facing helper must stay on Twilio's own Jackson 2.
3. **JACKSON_3** for COMPILE TwilioSmsDeliveryStrategy.java (model call 20, attempt 1, US$0.07)
   - Files: `src/main/java/org/octri/messaging/sms/TwilioSmsDeliveryStrategy.java`
   - Why: The Twilio SDK only works with Jackson 2. TwilioHelper throws Jackson 2's checked `JsonProcessingException`, and Jackson 3 is not on the classpath, so catch that exception instead.
4. **JACKSON_3** for COMPILE TwilioPhoneNumberDeserializerTest.java (model call 23, attempt 1, US$0.08)
   - Files: `src/test/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializerTest.java`
   - Why: The deserializer under test still uses the Jackson 2 API, as the Twilio SDK requires. The test must use the same Jackson 2 API, which Twilio puts on the classpath.

## Errors left

6 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 17 | US$0.35 |
| fix | 9 | US$0.66 |
| report | 1 | US$0.04 |
| **Total** | **27** | **US$1.05** |

143847 input and 23932 output tokens.

---

Run `20261207-132146-29bb`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
