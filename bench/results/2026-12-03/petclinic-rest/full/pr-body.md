## Spring Boot 3.5.7 to 4.2.0

Outcome: **PARTIAL** (every remaining error is blocked or reported). The build is not green yet: see "Needs a decision" below.

This run upgraded Spring Boot from 3.5.7 to 4.2.0 and ended PARTIAL: it stopped because every remaining error is blocked or reported, with 269 errors still left and no tests run after the upgrade (216 passed before). The recipe changed 17 files, covering `pom.xml`, the JDBC repository implementations, `BindingErrorsResponse.java`, the REST controller tests and the test `application.properties`. One model fix was kept: in `JpaOwnerRepositoryImpl.java`, a Javadoc-only import from the removed hibernate5 package now points to `OpenEntityManagerInViewFilter`. The most important thing to check is the openapi-generator-maven-plugin configuration in `pom.xml`. Every blocked error comes from generated DTOs under `target/` (such as `OwnerDto.java`, `OwnerFieldsDto.java` and `ApiUtil.java`) that still import `javax.*`, so the build cannot compile until someone allows a pom change such as setting `useJakartaEe` or `useSpringBoot3`.

Worth a second look:
- The seven REST controller test files are flagged for security review after the recipe changed them, although TestGuard confirmed their assertions are unchanged.
- One blocked option suggests a `useSpringBoot4` setting "if 7.18 supports it", which the run did not verify.

### What changed

- OpenRewrite recipe: 17 files, +130 -128
- UNKNOWN: 1 patch in `src/main/java/org/springframework/samples/petclinic/repository/jpa/JpaOwnerRepositoryImpl.java`
  - Spring Framework 7 removed the hibernate5 package. The import was only used in Javadoc, so it now links to the JPA equivalent, OpenEntityManagerInViewFilter.

### Review closely

- [ ] Security-related: `src/test/java/org/springframework/samples/petclinic/rest/controller/OwnerRestControllerTests.java`: recipe
- [ ] Security-related: `src/test/java/org/springframework/samples/petclinic/rest/controller/PetRestControllerTests.java`: recipe
- [ ] Security-related: `src/test/java/org/springframework/samples/petclinic/rest/controller/PetTypeRestControllerTests.java`: recipe
- [ ] Security-related: `src/test/java/org/springframework/samples/petclinic/rest/controller/SpecialtyRestControllerTests.java`: recipe
- [ ] Security-related: `src/test/java/org/springframework/samples/petclinic/rest/controller/UserRestControllerTests.java`: recipe
- [ ] Security-related: `src/test/java/org/springframework/samples/petclinic/rest/controller/VetRestControllerTests.java`: recipe
- [ ] Security-related: `src/test/java/org/springframework/samples/petclinic/rest/controller/VisitRestControllerTests.java`: recipe
- [ ] pom.xml: `pom.xml`: recipe
- [ ] Test file: `src/test/java/org/springframework/samples/petclinic/rest/controller/OwnerRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/springframework/samples/petclinic/rest/controller/PetRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/springframework/samples/petclinic/rest/controller/PetTypeRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/springframework/samples/petclinic/rest/controller/SpecialtyRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/springframework/samples/petclinic/rest/controller/UserRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/springframework/samples/petclinic/rest/controller/VetRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/java/org/springframework/samples/petclinic/rest/controller/VisitRestControllerTests.java`: recipe; assertions unchanged (checked by TestGuard)
- [ ] Test file: `src/test/resources/application.properties`: recipe

### Needs a decision

- [ ] **COMPILE OwnerDto.java:14**: model says a person must decide: `OwnerDto.java` is generated under `target/`, so openapi-generator overwrites any edit on the next build. The real fix is in the openapi-generator-maven-plugin config in `pom.xml`, but pom edits are not allowed for this class. Options:
  1. Allow a pom edit to set `<useSpringBoot3>true</useSpringBoot3>` or `<useJakartaEe>true</useJakartaEe>`.
  2. Use custom templates.
- [ ] **COMPILE OwnerDto.java:21**: model says a person must decide: `OwnerDto.java` is generated into `target/` and gets overwritten on every build, so editing it cannot fix the error. The real cause is the openapi-generator plugin in `pom.xml`: it emits `javax.*` imports, and pom edits aren't allowed here. Options:
  1. Allow a pom change that sets `useSpringBoot3=true` or `useJakartaEe=true` in the generator `configOptions`.
  2. Add `jakarta.annotation-api` and set `useJakartaEe`.
- [ ] **COMPILE OwnerDto.java:29**: model says a person must decide: This file is generated under `target/` and is rebuilt on every Maven run, so editing it will not last. The generator still emits `javax.*` imports. A person must allow a pom.xml change to the openapi-generator-maven-plugin config. Options:
  1. set `useSpringBoot3=true` or `useJakartaEe=true` (this switches imports to `jakarta.*`);
  2. or add `jakarta.annotation-api` and adjust `annotationLibrary`/`hideGenerationTimestamp`.
- [ ] **COMPILE OwnerFieldsDto.java:11**: model says a person must decide: The file is generated into `target/` by openapi-generator, so any edit is overwritten on the next build. The real fix is in `pom.xml`, which this class may not edit. Options:
  1. Allow a `pom.xml` edit: add `<useJakartaEe>true</useJakartaEe>` to the openapi-generator-maven-plugin `configOptions`.
  2. Customize the generator templates.
- [ ] **COMPILE UserDto.java:39**: model says a person must decide: UserDto.java is generated by openapi-generator under target/, so edits are overwritten on the next build. The generator still emits javax.validation and javax.annotation imports. Options: (a) Allow a pom.xml edit to set `<useJakartaEe>true</useJakartaEe>` (or `useSpringBoot3=true`) in the openapi-generator plugin configOptions. (b) Use a custom generator template.
- [ ] **COMPILE ApiUtil.java:5**: model says a person must decide: ApiUtil.java is regenerated by openapi-generator on every build, so editing it will not last. The fix belongs in pom.xml, which this class may not edit. Options: in the openapi-generator plugin configOptions, add `<useSpringBoot3>true</useSpringBoot3>` or `<useJakartaEe>true</useJakartaEe>`, and upgrade the generator plugin version if needed.
- [ ] **COMPILE OwnerFieldsDto.java:62**: model says a person must decide: The generator emits `javax.validation` imports, and the target file is regenerated on every build, so editing it won't stick. The real fix is in pom.xml, which is not allowed here. Options: (a) Allow a pom edit to set `useJakartaEe=true` or `useSpringBoot3=true` in the openapi-generator-maven-plugin `configOptions`. (b) Upgrade the generator plugin version.
- [ ] **COMPILE OwnerFieldsDto.java:62**: model says a person must decide: This file is generated by openapi-generator using `javax.*` imports, so a manual edit is lost on the next build. The real fix is a pom.xml change, which this class does not allow. Options:
  1. Allow a pom.xml edit to set openapi-generator `configOptions` `useSpringBoot3`/`useJakartaEe=true` (or `useSpringBoot4` if 7.18 supports it).
  2. Upgrade the generator plugin.
- [ ] **COMPILE OwnerFieldsDto.java:62**: model says a person must decide: This file is generated into `target/` by openapi-generator and is overwritten on every build, so editing it cannot fix the error. The generator emits `javax.validation`, which Boot 4 no longer provides. The fix needs a pom.xml change, which is not allowed for this class. Options:
  1. Set `useSpringBoot3`/`useJakartaEe=true` in the openapi-generator plugin `configOptions`.
  2. Add a `javax.validation` dependency (not recommended).
- [ ] **COMPILE OwnerDto.java:173**: model says a person must decide: `OwnerDto.java` is generated under `target/` and is overwritten on every build, so a patch there won't last. The generator still emits `javax.validation`, so `@Min` isn't found. The real fix is in `pom.xml`, which this class may not edit. Options: (a) Allow a `pom.xml` edit setting `<useJakartaEe>true</useJakartaEe>` in the openapi-generator-maven-plugin `configOptions`. (b) Add a new class for generator config.
- [ ] **COMPILE ProblemDetailDto.java:116**: model says a person must decide: `ProblemDetailDto.java` is generated into `target/` and is rebuilt on every build, so editing it cannot fix the error. The generator still emits `javax.validation`/`javax.annotation` imports. Pom edits are not allowed for this class. Options: (a) Allow a pom edit adding `<useJakartaEe>true</useJakartaEe>` to openapi-generator-maven-plugin `configOptions`. (b) Upgrade or adjust the generator templates.

### Tests

Executed (run minus skipped): 216 before, none after.

---

Generated by Ferryman (run `20261203-045900-562d`, 25 model call(s), US$0.52). The full report is `report.md` in the run folder.
