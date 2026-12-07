# Ferryman

On 20 real apps, Ferryman v0.2 takes green builds from 3 to 10 and compiling builds from 3 to 14. On 5 new held-out apps, none goes green and 1 compiles.

An open-source CLI that upgrades Spring Boot 3.5 Maven apps to Spring Boot 4.2: OpenRewrite first, then a guarded AI fix loop on whatever is still broken, then a report for the human who merges it.

![Ferryman fixing Spring Security 7 errors](docs/demo.gif)

**Status:** v0.2: experimental. Read the report before merging anything.

## Results (UpgradeBench, 2026-12-07)

25 real open-source apps, each upgraded twice from a pinned commit: recipe only, and recipe + Ferryman. Each row compares the same apps in both modes.

| Apps | Recipe only: green | Ferryman: green | Compiling (recipe → Ferryman) | Median cost |
|---|---|---|---|---|
| Tuning (20): used while building Ferryman | 3/20 | 10/20 | 3 → 14 | US$0.36 |
| Heldout (5): new for v0.2, run once | 0/5 | 0/5 | 0 → 1 | US$0.54 |
| All 25 | 3/25 | 10/25 | 3 → 15 | US$0.39 |

On the 20 tuning apps, v0.1 got 8 green and 13 compiling. Each app ran once per mode, so single apps can move by chance.

The heldout apps stopped on a Ferryman bug (fixed after the run), Kotlin tests Ferryman won't edit yet, Spring Cloud not yet supporting Boot 4.2, and a test using a Jackson 2 module that Jackson 3 removed.

Details: [bench/results/2026-12-07-2/RESULTS.md](bench/results/2026-12-07-2/RESULTS.md) (v0.1: [2026-12-03](bench/results/2026-12-03/RESULTS.md)). What a run hands you: [docs/sample-report.md](docs/sample-report.md).

## How it works

1. **Baseline**: build and test the app as it is. A red baseline stops the run.
2. **Recipe**: OpenRewrite's Spring Boot 4 migration, via `rewrite-maven-plugin`, on a new branch `ferryman/boot4`. Ferryman works in a local clone under ~/.ferryman/work, then brings the branch back into your repo. Nothing is pushed.
3. **Formatter**: the project's own formatter (spotless, spring-javaformat), no AI.
4. **Guarded fix loop**: Claude classifies each remaining error ([failure classes](docs/failure-classes.md)) and proposes a small diff. Ferryman applies it, rebuilds, and keeps it only if the targeted error is gone and nothing new broke. Edits are limited per class, and there is a cost cap (`--max-cost`, default US$3). Kotlin works too, except test edits, which come as a diff to apply by hand.
5. **Report**: `report.md`, `report.html` and `pr-body.md`, with every change, who made it (recipe or model), what is left and what to check closely.

**What it never does**
- Weaken, skip or delete tests. TestGuard refuses any patch that changes what a test asserts.
- Push, or touch your branch. Everything stays on a local branch for you to review.
- Run a build outside the Docker sandbox, or send `.env` files to the model. Secrets are masked first.

## Quick start

Needs Java 21, Maven, Docker and an `ANTHROPIC_API_KEY`. The app must be a Maven project in a git repo with no uncommitted changes.

```bash
mvn -q package -DskipTests
java -jar target/ferryman-0.2.0.jar run path/to/your-app
```

The report goes to `~/.ferryman/runs/<run-id>/`. Add `--allow-build-edits` to let the fix loop change plugins and build settings in `pom.xml`.

## Compared with GitHub Copilot and Amazon Q

[GitHub Copilot modernization for Java](https://learn.microsoft.com/en-us/azure/developer/java/migration/migrate-github-copilot-app-modernization-for-java) and [Amazon Q Developer code transformation](https://docs.aws.amazon.com/amazonq/latest/qdeveloper-ug/how-CT-works.html) do far more: Java version upgrades, Gradle, CVE checks, test generation, cloud deployment, all inside your IDE. Ferryman does one thing: Spring Boot 3.5 → 4.2 on Maven. It is open source, runs from a terminal with your own API key, builds only in a local sandbox, and publishes its benchmark, failures included. I haven't run either tool on UpgradeBench, so there is no head-to-head number here.

## What's next (v0.3)

- **Kotlin test edits**, verified like Java ones. Both Kotlin heldout apps stopped there.
- **Spring Cloud**: check the release train against Boot 4.2 up front.
- **Repeated runs**, so the benchmark shows the spread, not one draw.
- **A fresh heldout set**, since v0.2's is used.

## How this was built

I've upgraded 10+ production services across Java and Spring versions by hand at work; Ferryman automates the part that took longest. I designed the architecture, the guardrails and the benchmark. Claude Code was my pair programmer, and I reviewed every change.

Apache License 2.0. See [LICENSE](LICENSE).
