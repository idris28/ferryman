# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.16 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

_Summary not available: recipe-only run, no model calls_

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

None: the recipe and the project formatter did everything.

---

Run `20261202-213129-ac49`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
