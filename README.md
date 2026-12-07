# Ferryman

On 15 real apps, Ferryman takes green builds from 1 to 6 and compiling builds from 1 to 11. On 5 held-out apps it adds nothing yet.

An open-source CLI that upgrades Spring Boot 3.5 Maven apps to Spring Boot 4.2: OpenRewrite first, then a guarded AI fix loop on whatever is still broken, then a report for the human who merges it.

![Ferryman fixing Spring Security 7 errors](docs/demo.gif)

**Status:** v0.1: experimental. Read the report before merging anything.

## Results (UpgradeBench, 2026-12-03)

20 real open-source apps, each upgraded twice from a pinned commit: recipe only, and recipe + Ferryman. Each row compares the same apps in both modes.

| Apps | Recipe only: green | Ferryman: green | Compiling (recipe → Ferryman) | Median cost |
|---|---|---|---|---|
| Tuning (15): used while building Ferryman | 1/15 | 6/15 | 1 → 11 | US$0.37 |
| Heldout (5): never seen while building | 2/5 | 2/5 | 2 → 2 | US$0.21 |
| All 20 | 3/20 | 8/20 | 3 → 13 | US$0.35 |

The heldout apps show no gain yet mostly because their remaining errors are in build configuration (code generators, pinned versions, plugin settings) that v0.1 isn't allowed to edit.

Full table with rates, times and refused patches, plus per-app results, failure classes and notes: [bench/results/2026-12-03/RESULTS.md](bench/results/2026-12-03/RESULTS.md). What a run hands you: [docs/sample-report.md](docs/sample-report.md).

## How it works

1. **Baseline**: build and test the app as it is. A red baseline stops the run.
2. **Recipe**: OpenRewrite's Spring Boot 4 migration, via `rewrite-maven-plugin`, on a new branch `ferryman/boot4`. Ferryman works in a local clone under ~/.ferryman/work, then brings the branch back into your repo. Nothing is pushed.
3. **Formatter**: the project's own formatter (spotless, spring-javaformat), no AI.
4. **Guarded fix loop**: Claude classifies each remaining error ([failure classes](docs/failure-classes.md)) and proposes a small diff. Ferryman applies it, rebuilds, and keeps it only if the targeted error is gone and nothing new broke. Edits are limited per class, and there is a cost cap (`--max-cost`, default US$3).
5. **Report**: `report.md`, `report.html` and `pr-body.md`, with every change, who made it (recipe or model), what is left and what to check closely.

**What it never does**
- Weaken, skip or delete tests. TestGuard refuses any patch that changes what a test asserts.
- Push, or touch your branch. Everything stays on a local branch for you to review.
- Run a build outside the Docker sandbox, or send `.env` files to the model. Secrets are masked first.

## Quick start

Needs Java 21, Maven, Docker and an `ANTHROPIC_API_KEY`. The app must be a Maven project in a git repo with no uncommitted changes.

```bash
mvn -q package -DskipTests
java -jar target/ferryman-0.1.1.jar run path/to/your-app
```

The report goes to `~/.ferryman/runs/<run-id>/`. Add `--allow-build-edits` to let the fix loop change plugins and build settings in `pom.xml`.

## Compared with GitHub Copilot and Amazon Q

[GitHub Copilot modernization for Java](https://learn.microsoft.com/en-us/azure/developer/java/migration/migrate-github-copilot-app-modernization-for-java) and [Amazon Q Developer code transformation](https://docs.aws.amazon.com/amazonq/latest/qdeveloper-ug/how-CT-works.html) do far more: Java version upgrades, Gradle, CVE checks, test generation, cloud deployment, all inside your IDE. Ferryman does one thing: Spring Boot 3.5 → 4.2 on Maven. It is open source, runs from a terminal with your own API key, builds only in a local sandbox, and publishes its benchmark, failures included. I haven't run either tool on UpgradeBench, so there is no head-to-head number here.

## What's next (v0.2)

- **BUILD_CONFIG**: a class for generator settings, pinned version properties and plugin config, the main blocker on the heldout apps.
- **JACKSON2_ONLY_LIBRARY**: keep Jackson 2 at call sites of libraries that only accept it (Twilio, zjsonpatch, json-schema).
- **SPRING_FRAMEWORK_7**: Framework API removals that currently land in `UNKNOWN`.
- **Mapper-config context**: send the app's Jackson configuration along with Jackson errors, so fixes land app-wide, not in one class.
- **A fresh heldout set**, since v0.1's heldout apps have now been looked at.

## How this was built

I've upgraded 10+ production services across Java and Spring versions by hand at work; Ferryman automates the part that took longest. I designed the architecture, the guardrails and the benchmark. Claude Code was my pair programmer, and I reviewed every change.

Apache License 2.0. See [LICENSE](LICENSE).
