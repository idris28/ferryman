# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.7 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The upgrade from Spring Boot 3.5.7 to 4.2.0 finished GREEN and stopped because the build is green, with all 216 tests passing before and after and no failures, errors or skips. Most of the change came from the recipe across 17 files, mainly the JDBC repository implementations, the REST controller tests and `pom.xml`. Three small model-made fixes followed. One added `useJakartaEe` to the openapi-generator config in `pom.xml` so `OwnerDto.java` gets `jakarta` imports. One repointed a Javadoc-only hibernate5 import in `JpaOwnerRepositoryImpl.java`. One replaced the removed Jackson 3 `visibility(...)` call in `BindingErrorsResponse.java` with `changeDefaultVisibility`. The most important thing to check is the seven `*RestControllerTests.java` files, which were flagged as security-relevant. The recipe changed them, and although TestGuard confirmed their assertions are unchanged, a passing suite can't show whether their security setup still tests the same thing.

Worth a second look:
- `BindingErrorsResponse.java` now sets field visibility to ANY through a different Jackson 3 API, so check that its serialized JSON shape matches what clients expect.
- `pom.xml` was changed by both the recipe and the `useJakartaEe` patch, so read the combined diff together.

## Look closely

Read these changes line by line before merging.

### Security-related

These files use Spring Security. Check that no rule got more open.

- `src/test/java/org/springframework/samples/petclinic/rest/controller/OwnerRestControllerTests.java`: recipe
- `src/test/java/org/springframework/samples/petclinic/rest/controller/PetRestControllerTests.java`: recipe
- `src/test/java/org/springframework/samples/petclinic/rest/controller/PetTypeRestControllerTests.java`: recipe
- `src/test/java/org/springframework/samples/petclinic/rest/controller/SpecialtyRestControllerTests.java`: recipe
- `src/test/java/org/springframework/samples/petclinic/rest/controller/UserRestControllerTests.java`: recipe
- `src/test/java/org/springframework/samples/petclinic/rest/controller/VetRestControllerTests.java`: recipe
- `src/test/java/org/springframework/samples/petclinic/rest/controller/VisitRestControllerTests.java`: recipe

### pom.xml

Dependency and build changes.

- `pom.xml`: recipe, patch (call 2, BUILD_CONFIG)

### Test file

Check that every test still checks what it did before.

- `src/test/java/org/springframework/samples/petclinic/rest/controller/OwnerRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/springframework/samples/petclinic/rest/controller/PetRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/springframework/samples/petclinic/rest/controller/PetTypeRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/springframework/samples/petclinic/rest/controller/SpecialtyRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/springframework/samples/petclinic/rest/controller/UserRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/springframework/samples/petclinic/rest/controller/VetRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/java/org/springframework/samples/petclinic/rest/controller/VisitRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- `src/test/resources/application.properties`: recipe

## Decisions for you

None.

## Tests

| | Before (Boot 3) | After (Boot 4) |
|---|---|---|
| Executed (run minus skipped) | 216 | 216 |
| Run / failures / errors / skipped | 216 / 0 / 0 / 0 | 216 / 0 / 0 / 0 |

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 17 | +130 -128 |
| Project formatter (Stage 1b) | 0 | - |
| Fix loop: BUILD_CONFIG (1 patch) | 1 | +1 -0 |
| Fix loop: SPRING_FRAMEWORK_7 (1 patch) | 1 | +2 -2 |
| Fix loop: JACKSON_3 (1 patch) | 1 | +1 -1 |

### Recipe

- `pom.xml`
- `src/main/java/org/springframework/samples/petclinic/repository/jdbc/JdbcOwnerRepositoryImpl.java`
- `src/main/java/org/springframework/samples/petclinic/repository/jdbc/JdbcPetRepositoryImpl.java`
- `src/main/java/org/springframework/samples/petclinic/repository/jdbc/JdbcPetTypeRepositoryImpl.java`
- `src/main/java/org/springframework/samples/petclinic/repository/jdbc/JdbcSpecialtyRepositoryImpl.java`
- `src/main/java/org/springframework/samples/petclinic/repository/jdbc/JdbcUserRepositoryImpl.java`
- `src/main/java/org/springframework/samples/petclinic/repository/jdbc/JdbcVetRepositoryImpl.java`
- `src/main/java/org/springframework/samples/petclinic/repository/jdbc/JdbcVisitRepositoryImpl.java`
- `src/main/java/org/springframework/samples/petclinic/rest/controller/BindingErrorsResponse.java`
- `src/test/java/org/springframework/samples/petclinic/rest/controller/OwnerRestControllerTests.java`
- `src/test/java/org/springframework/samples/petclinic/rest/controller/PetRestControllerTests.java`
- `src/test/java/org/springframework/samples/petclinic/rest/controller/PetTypeRestControllerTests.java`
- `src/test/java/org/springframework/samples/petclinic/rest/controller/SpecialtyRestControllerTests.java`
- `src/test/java/org/springframework/samples/petclinic/rest/controller/UserRestControllerTests.java`
- `src/test/java/org/springframework/samples/petclinic/rest/controller/VetRestControllerTests.java`
- `src/test/java/org/springframework/samples/petclinic/rest/controller/VisitRestControllerTests.java`
- `src/test/resources/application.properties`

### Kept patches

1. **BUILD_CONFIG** for COMPILE OwnerDto.java (model call 2, attempt 1, US$0.07)
   - Files: `pom.xml`
   - Why: openapi-generator ignores useSpringBoot4 and generates `javax` imports; `useJakartaEe` makes it generate `jakarta.validation`/`jakarta.annotation` for Boot 4.
2. **SPRING_FRAMEWORK_7** for COMPILE JpaOwnerRepositoryImpl.java (model call 4, attempt 1, US$0.05)
   - Files: `src/main/java/org/springframework/samples/petclinic/repository/jpa/JpaOwnerRepositoryImpl.java`
   - Why: The hibernate5 import was only used in Javadoc. It now points to JPA's OpenEntityManagerInViewFilter, so runtime behaviour is unchanged.
3. **JACKSON_3** for COMPILE BindingErrorsResponse.java (model call 6, attempt 1, US$0.07)
   - Files: `src/main/java/org/springframework/samples/petclinic/rest/controller/BindingErrorsResponse.java`
   - Why: The Jackson 3 `MapperBuilder` dropped `visibility(...)`; `changeDefaultVisibility` with `VisibilityChecker.withVisibility` sets field visibility to ANY.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.05 |
| fix | 3 | US$0.19 |
| report | 1 | US$0.02 |
| **Total** | **7** | **US$0.26** |

51670 input and 2668 output tokens.

---

Run `20261207-113626-5e1e`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
