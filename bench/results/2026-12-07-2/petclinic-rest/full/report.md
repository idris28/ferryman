# Ferryman migration report

**Outcome: GREEN**: Spring Boot 3.5.7 to 4.2.0 on branch `ferryman/boot4` (build is green).

## Summary

The run finished GREEN, upgrading Spring Boot from 3.5.7 to 4.2.0 on branch `ferryman/boot4`, and stopped because the build is green, with all 216 tests passing both before and after. Most of the change came from the recipe, which touched 17 files across the JDBC repositories, the REST controller tests and `pom.xml`. Three compile failures needed model-written fixes on top of the recipe:
- a `useJakartaEe` setting for openapi-generator in `pom.xml`
- a Javadoc-only import swap in `JpaOwnerRepositoryImpl.java` away from the removed hibernate5 package
- a Jackson 3 visibility API change in `BindingErrorsResponse.java`

The most important thing to check is the recipe's changes to the seven `*RestControllerTests.java` files, which are flagged as security-relevant. TestGuard confirmed their assertions are unchanged, but a passing suite does not show whether the security setup those tests run under still matches what they covered on 3.5.7.

Worth a second look:
- `pom.xml` was changed by both the recipe and the BUILD_CONFIG patch, so confirm the openapi-generator configuration produces the `jakarta.validation` and `jakarta.annotation` imports you expect.
- `BindingErrorsResponse.java` now uses `changeDefaultVisibility` with `VisibilityChecker.withVisibility` to keep field visibility at ANY, which is worth checking against the error response JSON your clients rely on.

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
   - Why: openapi-generator ignores `useSpringBoot4` and falls back to `javax`. `useJakartaEe` makes it generate `jakarta.validation` and `jakarta.annotation` imports.
2. **SPRING_FRAMEWORK_7** for COMPILE JpaOwnerRepositoryImpl.java (model call 4, attempt 1, US$0.05)
   - Files: `src/main/java/org/springframework/samples/petclinic/repository/jpa/JpaOwnerRepositoryImpl.java`
   - Why: The hibernate5 package was removed in Framework 7, and the import was only used in Javadoc. The Javadoc now points at the JPA equivalent, OpenEntityManagerInViewFilter.
3. **JACKSON_3** for COMPILE BindingErrorsResponse.java (model call 6, attempt 1, US$0.08)
   - Files: `src/main/java/org/springframework/samples/petclinic/rest/controller/BindingErrorsResponse.java`
   - Why: Jackson 3 removed `MapperBuilder.visibility(...)`. The replacement is `changeDefaultVisibility` with `VisibilityChecker.withVisibility`, which keeps field visibility set to ANY.

## Model calls

| Step | Calls | Cost |
|---|---|---|
| classify | 3 | US$0.05 |
| fix | 3 | US$0.20 |
| report | 1 | US$0.03 |
| **Total** | **7** | **US$0.27** |

51817 input and 2977 output tokens.

---

Run `20261207-132838-f50a`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
