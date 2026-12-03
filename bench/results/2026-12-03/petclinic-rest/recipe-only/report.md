# Ferryman migration report

**Outcome: BLOCKED**: Spring Boot 3.5.7 to 4.2.0 on branch `ferryman/boot4` (recipe-only: the errors left need the fix loop).

## Summary

_Summary not available: recipe-only run, no model calls_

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

- `pom.xml`: recipe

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
| Executed (run minus skipped) | 216 | none |
| Run / failures / errors / skipped | 216 / 0 / 0 / 0 | none |

The last build stopped before the tests ran.

## What changed

| Step | Files | Lines |
|---|---|---|
| OpenRewrite recipe | 17 | +130 -128 |
| Project formatter (Stage 1b) | 0 | - |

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

## Errors left

100 errors are still in the last build. See the decisions and environment issues above.

## Model calls

None: the recipe and the project formatter did everything.

---

Run `20261202-212939-b78c`. Every model call, with its prompt files and diff, is in `attempts.jsonl` next to this report.
