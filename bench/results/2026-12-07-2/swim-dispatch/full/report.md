# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The run finished GREEN, upgrading Spring Boot from 3.5.16 to 4.2.0 on branch `ferryman/boot4`, and stopped because the build is green, with all 39 tests passing both before and after. The OpenRewrite recipe did all the work: it changed 8 files in `dispatch-service` (+64/−50 lines), and the formatter then touched 5 of them, with no model calls made (US$0). The file to check most carefully is `dispatch-service/pom.xml`, because it was rewritten by the recipe alone and sets the dependency versions for the whole service.

Worth a second look:
- The run data still records 1 error remaining (`errorsLeft`: 1) despite the green outcome, so confirm what it is before merging.
- `DispatcherUseCaseTest.java` was changed by both the recipe and the formatter; TestGuard confirmed its assertions are unchanged, but the rest of the edits should still be read.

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
| report | 1 | US$0.01 |
| **Total** | **1** | **US$0.01** |

1610 input and 416 output tokens.

---

Run `20261207-133746-7610`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
