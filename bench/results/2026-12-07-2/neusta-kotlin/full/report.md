# Ferryman migration report

**Outcome: PARTIAL**: Spring Boot 3.5.8 to 4.2.0 on branch `ferryman/boot4` (every remaining error is blocked or reported).

## Summary

This run is PARTIAL: the upgrade from Spring Boot 3.5.8 to 4.2.0 on branch `ferryman/boot4` stopped because every remaining error is either blocked or reported, with 3 errors left. The test suite was not run after the upgrade, so there is no post-upgrade result to compare against the 106 passing tests from before. The main change is the recipe edit across 5 files, plus one kept patch in `pom.xml` that removes the Kotlin 1.9.25 version pins. The pinned compiler cannot read Kotlin 2.x class files, so the Boot 4.2 BOM now aligns the compiler, stdlib and reflect versions. The most important check is `src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt`, which still fails to compile at lines 17 and 25. Its proposed `<T : Any>` bound on both `sendUploadRequest` signatures has to be applied by hand, because Ferryman can't verify Kotlin tests yet. Until that is done, none of the migrated tests can be confirmed.

Worth a second look:
- The run reports 3 errors left, but only 2 blocked items appear, so one remaining error has no explanation in the run data.
- `pom.xml` was changed by both the recipe and the model patch (call 2), so check the combined dependency and plugin versions together rather than reviewing each edit on its own.

## Look closely

Read these changes line by line before merging.

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe, patch (call 2, BUILD_CONFIG)

### Test file

Check that every test still checks what it did before.

- `src/test/kotlin/de/neusta/ncc/infrastructure/RoomRestControllerTest.kt`: recipe
- `src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt`: recipe
- `src/test/kotlin/de/neusta/ncc/infrastructure/mapper/CsvImportMapperTest.kt`: recipe

## Decisions for you

- [ ] **COMPILE UploadRequestSender.kt:17**: Kotlin test file needs a change; Ferryman can't verify Kotlin tests yet. Option: apply this change by hand: diff --git a/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt b/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt --- a/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt +++ b/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt @@ -14,11 +14,11 @@ class UploadRequestSender { @Autowired private lateinit var testRestTemplate: TestRestTemplate +    fun <T : Any> sendUploadRequest(file: String?, responseType: Class<T>): ResponseEntity<T> { return sendUploadRequest(file, HttpMethod.POST, responseType) } +    fun <T : Any> sendUploadRequest(file: String?, httpMethod: HttpMethod, responseType: Class<T>): ResponseEntity<T> { val fileSystemResource = buildFileResource(file) val requestEntity = buildHttpEntity(fileSystemResource)
  1. fun <T> sendUploadRequest(file: String?, responseType: Class<T>): ResponseEntity<T> {
  2. fun <T> sendUploadRequest(file: String?, httpMethod: HttpMethod, responseType: Class<T>): ResponseEntity<T> {
- [ ] **COMPILE UploadRequestSender.kt:25**: Kotlin test file needs a change; Ferryman can't verify Kotlin tests yet. Option: apply this change by hand: --- a/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt +++ b/src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt @@ -14,11 +14,11 @@ class UploadRequestSender { @Autowired private lateinit var testRestTemplate: TestRestTemplate +    fun <T : Any> sendUploadRequest(file: String?, responseType: Class<T>): ResponseEntity<T> { return sendUploadRequest(file, HttpMethod.POST, responseType) } +    fun <T : Any> sendUploadRequest(file: String?, httpMethod: HttpMethod, responseType: Class<T>): ResponseEntity<T> { val fileSystemResource = buildFileResource(file) val requestEntity = buildHttpEntity(fileSystemResource)
  1. fun <T> sendUploadRequest(file: String?, responseType: Class<T>): ResponseEntity<T> {
  2. fun <T> sendUploadRequest(file: String?, httpMethod: HttpMethod, responseType: Class<T>): ResponseEntity<T> {

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 106 | none |
| Run / failures / errors / skipped | 106 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 5 | +34 -50 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: BUILD_CONFIG (1 patch) | 1 | +0 -3 |

### Recipe

- `pom.xml`
- `src/main/kotlin/de/neusta/ncc/infrastructure/mapper/CsvImportMapper.kt`
- `src/test/kotlin/de/neusta/ncc/infrastructure/RoomRestControllerTest.kt`
- `src/test/kotlin/de/neusta/ncc/infrastructure/UploadRequestSender.kt`
- `src/test/kotlin/de/neusta/ncc/infrastructure/mapper/CsvImportMapperTest.kt`

### Kept patches

1. **BUILD_CONFIG** for OTHER (model call 2, attempt 1, US$0.05)
   - Files: `pom.xml`
   - Why: The pinned Kotlin 1.9.25 compiler can't read Kotlin 2.x class files. Removing the pins lets the Boot 4.2 BOM align the compiler, stdlib and reflect versions.

## Errors left

3 errors are still in the last build. See the decisions and environment issues above.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.06 |
| fix | 3 | US$0.10 |
| report | 1 | US$0.02 |
| **Total** | **7** | **US$0.19** |

24068 input and 4534 output tokens.

---

Run `20261207-143541-dda4`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
