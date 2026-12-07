# Recorded Surefire report files

`jag-scss/`: two of [jag-scss](https://github.com/bcgov/jag-scss)'s (Apache License 2.0) `target/surefire-reports`
files from the 2026-12-07 bench run, after Ferryman's SoapConfig patch: the Spring context fails to start with
`NoUniqueBeanDefinitionException` (two primary ObjectMapper beans). Only `HealthControllerTests.txt`, the first class
to load the context, has the cause; `CourtControllerTests.txt` only says the context failed before.
