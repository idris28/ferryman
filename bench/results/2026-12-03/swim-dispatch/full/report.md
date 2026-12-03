# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The run finished GREEN: `dispatch-service` moved from Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4`, and it stopped because the build is green, with all 39 tests passing before and after and none skipped. The recipe did all the work, changing 8 files (+64/−50), including `pom.xml`, `application.yml` and classes such as `StreamingInAdapter`, `S3Adapter`, `EventMessageConverter`, `MetadataHelper` and `Metadata`; the formatter then touched 5 of those files, and no model calls were made. The most important check is `dispatch-service/pom.xml`: it carries the version and dependency changes that every other edit relies on, and passing tests only show that the 39 existing tests still pass, not that every changed dependency is exercised.

Worth a second look:
- The run data reports `errorsLeft: 1` even though the outcome is GREEN, so confirm what that remaining error is before merging.
- The recipe and formatter both edited `DispatcherUseCaseTest.java`; TestGuard says the assertions are unchanged, but check that the test setup still matches the original intent.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `dispatch-service/pom.xml`: recipe

### Test file

Check that every test still checks what it did before.

- `dispatch-service/src/test/java/de/muenchen/oss/swim/dispatcher/application/usecase/DispatcherUseCaseTest.java`: recipe; assertions unchanged (checked by TestGuard), Stage 1b formatter

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 39 | 39 |
| Run / failures / errors / skipped | 39 / 0 / 0 / 0 | 39 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 8 | +64 -50 |
| Project formatter (Stage 1b) | 5 | +8 -8 |

### Recipe

- `dispatch-service/pom.xml`
- `dispatch-service/src/main/java/de/muenchen/oss/swim/dispatcher/adapter/in/streaming/StreamingInAdapter.java`
- `dispatch-service/src/main/java/de/muenchen/oss/swim/dispatcher/adapter/out/s3/S3Adapter.java`
- `dispatch-service/src/main/java/de/muenchen/oss/swim/dispatcher/configuration/EventMessageConverter.java`
- `dispatch-service/src/main/java/de/muenchen/oss/swim/dispatcher/domain/helper/MetadataHelper.java`
- `dispatch-service/src/main/java/de/muenchen/oss/swim/dispatcher/domain/model/Metadata.java`
- `dispatch-service/src/main/resources/application.yml`
- `dispatch-service/src/test/java/de/muenchen/oss/swim/dispatcher/application/usecase/DispatcherUseCaseTest.java`

### Project formatter

- `dispatch-service/src/main/java/de/muenchen/oss/swim/dispatcher/adapter/out/s3/S3Adapter.java`
- `dispatch-service/src/main/java/de/muenchen/oss/swim/dispatcher/configuration/EventMessageConverter.java`
- `dispatch-service/src/main/java/de/muenchen/oss/swim/dispatcher/domain/helper/MetadataHelper.java`
- `dispatch-service/src/main/java/de/muenchen/oss/swim/dispatcher/domain/model/Metadata.java`
- `dispatch-service/src/test/java/de/muenchen/oss/swim/dispatcher/application/usecase/DispatcherUseCaseTest.java`

## Errors left

1 error is still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| report | 1 | US$0.02 |
| **Total** | **1** | **US$0.02** |

1612 input and 482 output tokens.

---

Run `20261203-093349-8ef6`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
