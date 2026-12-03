# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This run ended **PARTIAL** on the upgrade from Spring Boot 3.5.16 to 4.2.0, stopping because every remaining error is either blocked or reported. Two errors are still open, and the after-run executed 38 tests (1 error) against 46 before. The main change is the recipe's move of the Twilio messaging code to Jackson 3. Five follow-up patches then partly walked that back, because the Twilio 12.x SDK's `Message.fromJson` still requires a Jackson 2 `ObjectMapper`. The most important thing to check is `TwilioHelper.java` together with `pom.xml`. The kept patch (call 13) adds the Jackson 3 starter and replaces `fromJson` with Jackson 3 `readValue`, which the run marks as behaviour unverified, while the test patches restore Jackson 2 for Twilio. The Jackson 2-or-3 direction for the Twilio integration needs one decision that applies to both `TwilioHelper` and the read-only `TwilioPhoneNumberDeserializer`.

Worth a second look:
- Eight fewer tests ran after the upgrade than before, so the passing count does not cover the original suite.
- The remaining `TwilioHelperTest.java:62` error comes from Boot 4 no longer supplying Jackson 2's `jackson-datatype-jsr310`, which Twilio's own mapper needs.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe, patch (call 13, JACKSON_3)

### Test file

Check that every test still checks what it did before.

- `src/test/java/org/octri/messaging/sms/TwilioHelperTest.java`: recipe; assertions unchanged (checked by TestGuard), patch (call 15, JACKSON_3)
- `src/test/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializerTest.java`: recipe; assertions unchanged (checked by TestGuard), patch (call 17, JACKSON_3), patch (call 19, JACKSON_3)
- `src/test/java/org/octri/messaging/sms/TwilioSmsDeliveryStrategyTest.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/octri/test/messaging/TwilioTestUtils.java`: recipe; assertions unchanged (checked by TestGuard), patch (call 21, JACKSON_3)

## Decisions for you

- [ ] **COMPILE TwilioHelper.java:10**: no kept fix after 4 attempts
- [ ] **COMPILE TwilioHelper.java:12**: model says a person must decide: Twilio 12.x `Message.fromJson` requires a Jackson 2 `ObjectMapper`, so this code cannot move to Jackson 3. Fixing it also means editing the read-only `TwilioPhoneNumberDeserializer`. Options:
  1. Revert both files to Jackson 2 (`com.fasterxml.jackson`, which Twilio already brings in).
  2. Add `spring-boot-starter-jackson` and parse Twilio JSON with Jackson 3 directly. This is unverified.
  3. Upgrade Twilio once it supports Jackson 3.
- [ ] **COMPILE TwilioHelper.java:13**: model says a person must decide: Twilio 12.x's `Message.fromJson` takes a Jackson 2 `ObjectMapper`, which this Jackson 3 code cannot pass. `TwilioPhoneNumberDeserializer` is read-only and already on Jackson 3. Options:
  1. Revert both Twilio classes to Twilio's own transitive Jackson 2 (`com.fasterxml`).
  2. Add `spring-boot-starter-jackson` and replace `fromJson` with Jackson 3 `readValue`, accepting changed exceptions and deserialization.
  3. Upgrade Twilio once it supports Jackson 3.
- [ ] **COMPILE TwilioHelper.java:14**: model says a person must decide: Twilio's SDK uses Jackson 2: `Message.fromJson` takes a `com.fasterxml` `ObjectMapper`, and no Jackson 3 is on the classpath. A fix also needs the read-only `TwilioPhoneNumberDeserializer`. Options:
  1. Keep Jackson 2 for the Twilio integration and revert both files.
  2. Upgrade Twilio to a Jackson 3 release, if one exists.
  3. Add `spring-boot-starter-jackson` and replace Twilio's `fromJson`, accepting deserialization differences.
- [ ] **TEST TwilioHelperTest.java:62**: model says a person must decide: Twilio SDK uses Jackson 2, and Boot 4 no longer supplies Jackson 2's `jackson-datatype-jsr310`. The fix belongs in pom or `TwilioTestUtils`, neither of which I may edit. Options:
  1. Add test-scoped `com.fasterxml.jackson.datatype:jackson-datatype-jsr310`.
  2. Make `TwilioTestUtils` pass a mapper with `JavaTimeModule` registered.
  3. Upgrade Twilio once it supports Jackson 3.
- [ ] **OTHER **: model says a person must decide: Twilio SDK deserializes with its own Jackson 2 `ObjectMapper`, which needs Jackson 2 `jackson-datatype-jsr310`. Boot 4 no longer brings that in. The fix needs either: (a) editing TwilioHelperTest to register `JavaTimeModule` on its Twilio mapper (file not editable), or (b) adding `com.fasterxml.jackson.datatype:jackson-datatype-jsr310` to pom.xml (only starter dependencies are allowed).

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 46 | 38 |
| Run / failures / errors / skipped | 46 / 0 / 0 / 0 | 38 / 0 / 1 / 0 |

**1 test fails after the upgrade.**

**Fewer tests ran after the upgrade than before.**

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 8 | +47 -48 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: JACKSON_3 (5 patches) | 5 | +13 -9 |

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

1. **JACKSON_3** for COMPILE TwilioHelper.java (model call 13, attempt 1, US$0.10)
   - Files: `src/main/java/org/octri/messaging/sms/TwilioHelper.java`, `pom.xml`
   - Why: Adds the Jackson 3 starter and builds an immutable JsonMapper. Twilio's fromJson needs a Jackson 2 mapper, so `readValue` replaces it; behaviour unverified.
2. **JACKSON_3** for COMPILE TwilioHelperTest.java (model call 15, attempt 1, US$0.08)
   - Files: `src/test/java/org/octri/messaging/sms/TwilioHelperTest.java`
   - Why: Twilio SDK's `Message.fromJson` takes Jackson 2's `ObjectMapper`, which Twilio itself brings in. The recipe wrongly rewrote this third-party type, so the import is restored.
3. **JACKSON_3** for COMPILE TwilioPhoneNumberDeserializerTest.java (model call 17, attempt 1, US$0.06)
   - Files: `src/test/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializerTest.java`
   - Why: Jackson 3 `ObjectMapper` has no `getFactory()`. `ObjectMapper.createParser` returns a parser bound to the mapper's read context, so the deserializer's `readTree` still works.
4. **JACKSON_3** for COMPILE TwilioPhoneNumberDeserializerTest.java (model call 19, attempt 1, US$0.08)
   - Files: `src/test/java/org/octri/messaging/sms/TwilioPhoneNumberDeserializerTest.java`
   - Why: Jackson 3 removed `ObjectMapper.getDeserializationContext()`; mapper-created parsers expose their per-call `DeserializationContext` through `objectReadContext()`.
5. **JACKSON_3** for COMPILE TwilioTestUtils.java (model call 21, attempt 1, US$0.05)
   - Files: `src/test/java/org/octri/test/messaging/TwilioTestUtils.java`
   - Why: Twilio SDK's `Message.fromJson` needs a Jackson 2 `ObjectMapper`, which Twilio already brings in. The recipe wrongly rewrote these imports to Jackson 3.

## Errors left

2 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 11 | US$0.15 |
| fix | 14 | US$1.31 |
| report | 1 | US$0.03 |
| **Total** | **26** | **US$1.50** |

183111 input and 38234 output tokens.

---

Run `20261203-092339-2e5a`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
