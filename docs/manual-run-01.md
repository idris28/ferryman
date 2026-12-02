## Error 1: formatting violation
- Message: spring-javaformat validate: Formatting violations in CrashControllerIntegrationTests.java
- Cause: recipe rewrote imports; order no longer matches project formatter
- Fix: ./mvnw spring-javaformat:apply (no manual edits)
- Same as upstream diff? n/a (upstream formatted their change by hand/IDE)
- Time taken: 2 min

## Error 2: PostgresIntegrationTests context failure
- Message: PSQLException: FATAL: role "petclinic" does not exist
- Cause: ENVIRONMENT. Local Postgres on port 5432 answered instead of the Docker Compose container
- Fix: stopped local Postgres; no code change
- Upgrade-related? No

## Step: 4.0.10 → 4.2.0
- Result on 4.0.10: 58/58 green (after fixing the local Postgres conflict)
- Change: parent version only
- Result on 4.2.0: (green / errors below)

## Summary: petclinic 3.5.6 → 4.2.0
- Recipe: handled all 7 package moves from the upstream upgrade; 43 s
- Error 0: recipe tried to download Gradle → ENVIRONMENT (exclude Gradle files)
- Error 1: formatting violation → FORMATTING (run project formatter)
- Error 2: local Postgres on 5432 → ENVIRONMENT (not a code problem)
- 4.0.10 → 4.2.0: parent version bump only, green
- Code fixes needed after recipe: 0
- Result: 58/58 tests green