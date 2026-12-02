# UpgradeBench candidates: Spring Boot 3.5 -> 4.x (Maven)

For choosing the apps in `bench/apps.yaml`. Pinned commits, Boot versions and licences were spot-checked with the
GitHub API (petclinic, promregator, swim, spring-jwt, hawkbit); upgrade commits for petclinic, swim and hawkbit too.

Researched 2026-12-02. Each baseline was run with `ferryman run --baseline-only --timeout 20m <project>`
(sandbox: `mvn -B -ntp verify`, JDK 21, Maven 3.x, no Docker for Testcontainers, npm registry not reachable).
LOC = lines of all `*.java` under `src/` (main + test) of the module path. "Upstream Boot 4 commit" = first commit on the
default branch's first-parent history whose pom moved the `spring-boot-starter-parent` from 3.5.x to 4.x; the pinned
commit is its first parent (still 3.5.x), unless noted.

Result: **9 qualifying candidates** (target was 25-30). I stopped after checking about 45 repos in depth (more than the ~35 cap),
because most failed for sandbox reasons (Java 22-25, Testcontainers, private/SNAPSHOT deps, npm). See notes at the end.

## Qualifying candidates

| id | repo | licence | pinned commit (3.5.x) | module path | size (Java LOC) | features | upstream Boot 4 commit | baseline (run / fail / skip / time) | why it fits |
|---|---|---|---|---|---|---|---|---|---|
| petclinic | https://github.com/spring-projects/spring-petclinic | Apache-2.0 | 66747e344ec6d4ec5fce2c603c1b61eeeadda8ff (Boot 3.5.6) | . | medium, 3,631 | web, data-jpa, thymeleaf, validation, cache, actuator; Testcontainers/docker-compose tests are skipped (2) | 684adfe2ba18bf376046db35ffc23a8dca1bd530 (-> 4.0.0-M3) | GREEN 56 / 0 / 2 / 17s | Canonical sample. **Already used in ferryman development** - use as a control, not as an unseen case. Repo also has a Gradle build next to the pom. |
| petclinic-rest | https://github.com/spring-petclinic/spring-petclinic-rest | Apache-2.0 | 5030c754f15df05d07335bed2e5b61a5f6f40d1f (3.5.7) | . | medium, 7,961 | web, data-jpa, jdbc, security (SecurityFilterChain), validation, cache, aop, actuator, MapStruct, OpenAPI generator; direct `new ObjectMapper()` use (no customisation) | d8026bb5bcc58145b95a66a7f8e7694f0fae142f (-> 4.0.2, PR #289) | GREEN 216 / 0 / 0 / 34s | REST + Security + codegen plugins; upstream upgrade PR gives a reference diff. |
| petclinic-ai | https://github.com/spring-petclinic/spring-petclinic-ai | Apache-2.0 | ea0ba91730626a2123d8a95fb29768a76a6f4a93 (3.5.0) | . | medium, 4,093 | petclinic stack + Spring AI 1.0 (OpenAI/Azure OpenAI starters, vector store); direct ObjectMapper use | 0533182f77b6b4969591803d27e1f60247e5c4ef (-> 4.0.0) | GREEN 56 / 0 / 2 / 2m 8s | Third-party BOM (Spring AI) that must move with Boot 4. Shares much code with petclinic, so it partly overlaps the dev fixture. |
| promregator | https://github.com/promregator/promregator | Apache-2.0 | b603f9738f1ec73bcc561f889d9b2e000abba2b2 (3.5.9) | . | medium, 15,280 | web, security (SecurityFilterChain), thymeleaf, Cloud Foundry client, Prometheus/Micrometer, caching | d4fcb9b881a5a6f7343b42cac304317cd50d0302 (-> 4.0.8, merge of `spring-boot-4` into rel-1.3) | GREEN 200 / 0 / 0 / 1m 1s | Real production tool, 70 test classes, Security config. |
| spring-jwt | https://github.com/murraco/spring-boot-jwt | MIT | 72b5b8a24db42cdc514c9f6870f046d7039aada9 (3.5.13, default-branch HEAD) | . | small, 1,269 | web, data-jpa (H2), security (SecurityFilterChain + JWT filter), validation, ModelMapper, springdoc | none | GREEN 14 / 0 / 0 / 22s | Popular (1.7k stars) small JWT/Security app; no upstream upgrade, so it tests an unassisted upgrade. |
| netzgrafik | https://github.com/OpenRailAssociation/netzgrafik-editor-backend | Apache-2.0 | 1c28eef554b2bf1c191de786630b80348e5202fc (3.5.16) | . | medium, 5,999 | web, jooq, security + oauth2-resource-server (SecurityFilterChain), actuator, Flyway | 7a502d05040c21b90121c5692f603afdd350588c (-> 4.1.2, Dependabot bump merged as PR #73) | GREEN 47 / 0 / 0 / 17s | jOOQ + resource server; upstream went straight to 4.1. |
| swim-dispatch | https://github.com/it-at-m/swim | MIT | 5372925fff94edf2ab5d90cdea4d0cca60d8c201 (3.5.16) | dispatch-service | medium, 4,109 | web, data-jpa, mail, actuator, messaging (spring-cloud-stream Kafka, test binder), Spring Cloud BOM; custom message converter using ObjectMapper | 20c2985fe312f593c90b3bc65581c620a745a0ea (-> 4.0.7, "chore: upgrade to spring boot 4 (#405)") | GREEN 39 / 0 / 0 / 31s | Messaging + Spring Cloud release-train upgrade; module of a multi-service repo (each service has its own Boot parent). |
| spring-addons | https://github.com/ch4mpy/spring-addons | Apache-2.0 | 46328ef28cd46041e5982a09ce731d11d0ef1556 (3.5.3) | . (root, 33 poms) | large, 25,300 | library + samples: security (OIDC resource server/client SecurityFilterChain and SecurityWebFilterChain), web, webflux, data-jpa, oauth2-client, oauth2-resource-server, thymeleaf, cache, aop, actuator | d3ba8dc63aed1cfd2ee561c1f206eb4c41c22183 (-> 4.0.0-M1) | GREEN 416 / 0 / 0 / 4m 8s | Large multi-module, servlet + reactive security. Note: it is mainly a library (Boot starters) with sample apps, not one app. |
| hawkbit | https://github.com/eclipse-hawkbit/hawkbit | EPL-2.0 | 23cd368e00985d578067b3f4e198fb23c8b58a95 (3.5.13) | . (root, 51 poms) | large, 128,281 | web, data-jpa (H2), hateoas, security (several SecurityFilterChain configs), oauth2-client, validation, json; Jackson customisation (custom `JsonDeserializer` for MgmtDistributionSetAssignments) | 1be473b22c50e913aeb2d24e29e66a93b98c21cf (-> 4.0.5, "[#2845] Bump Spring boot to 4.x (#2941)") | GREEN 1830 / 0 / 68 / 9m 25s | Very large real product; 68 skipped tests are skipped by the project itself (not infrastructure errors). |

### Counts (qualifying)
- By size: small 1 (spring-jwt), medium 6 (petclinic, petclinic-rest, petclinic-ai, promregator, netzgrafik, swim-dispatch), large 2 (spring-addons, hawkbit).
- Jackson customisation (custom ObjectMapper bean, customizer, (de)serializer, @JsonComponent, Module bean): **1** (hawkbit). petclinic-rest, petclinic-ai and swim only use `ObjectMapper` directly.
- Spring Security config (SecurityFilterChain / SecurityWebFilterChain): **6** (petclinic-rest, promregator, spring-jwt, netzgrafik, spring-addons, hawkbit).
- With an upstream Boot 4 commit: **8** (all except spring-jwt).

## Rejected repos

| repo | licence | pinned / checked commit | reason |
|---|---|---|---|
| https://github.com/zhoozhoo/spring-load-development | Apache-2.0 | b5e315ced617cc53a966fbfbe9bc41a59406250f (upgrade b7a2771da14580ad9791024fc6452e2e8c941683) | Baseline RED before tests: Maven 4 POM (`modelVersion 4.1.0`, `<subprojects>`), sandbox Maven 3 cannot read it. Also Testcontainers-based tests. |
| https://github.com/navikt/basta | MIT | 78df1c157e2c63744d7af033611c15aec32d80d5 (upgrade d8bdb50594122794cc6c61d79ee14081fc209eb3) | Baseline RED: 289 run, 1 error, 2 skipped - `DatabaseScriptsTest` needs Docker (Testcontainers). Otherwise a good medium/large Jackson+Security app (23k LOC); would qualify if that test were excluded. |
| https://github.com/moshowgame/SpringBootCodeGenerator | MIT | 09bf6d8cdd5d55f04ed3a1c7f8b64bba93957d50 (HEAD, 3.5.8) | Baseline RED: 101 run, 6 failures - tests out of date with the code (view names, zip entries); broken upstream. |
| https://github.com/fred4jupiter/fredbet | MIT | 214b7c6f038202c1f2a86affed1aaf33684a0975 | Java 25 (`release version 25 not supported`, sandbox is JDK 21). |
| https://github.com/FAIRDataTeam/FAIRDataPoint | MIT | 888b539c5bf4576b79061b82f31ffa7793181a07 | Baseline RED: 440 run, 397 errors - needs MongoDB. |
| https://github.com/spring-io/start.spring.io | Apache-2.0 | 04f8f4da3625b1abe2bf8a29fc6e38dbb092e21f (upgrade 146888d000ed53911531fce855447e548db3401b) | Baseline RED: 742 run, 20 failures, 16 errors in `ProjectGenerationIntegrationTests` (builds generated projects, needs network/Docker). 10 min build. |
| https://github.com/saltpay/simple-ledger | Apache-2.0 | 8e746505b93b5011ebe92e2e28e50f7dc63d7efd | GREEN but only 4 tests (< 5). |
| https://github.com/ayberkaarda/EduCore | MIT | b5f191293986fad2c0af28036a60f8105b1b26cd | Java 25. |
| https://github.com/piratusss/Teryt | MIT | 80af37df48501c6f1da8186dbe94b3e1efb84b7d | Baseline RED: 138 run, 90 errors - IT classes fail to initialise (Testcontainers). Had Jackson + Security. |
| https://github.com/medizininformatik-initiative/dataportal-backend | Apache-2.0 | f7b13ab47337f2c3aaeba8b941947114736cf0c8 | Dependency `sq2cql` from project's own Maven repo cannot be resolved; also 13 Testcontainers test classes. |
| https://github.com/hugoalves-dev/SpringBoot-JobApplyTracker | MIT | 511d4c0f4cfbe75149d58760939dfbc4039f259e | Baseline RED: 429 run, 1 failure, 30 errors - application context fails in E2E tests (exact cause not determined; pom has Testcontainers). |
| https://github.com/pavann19/LedgerLine | Apache-2.0 | 5ef115f4d956b0c8dce7c412974a291e3e638185 | Baseline RED: 43 run, 25 errors - Testcontainers base class. |
| https://github.com/wimdeblauwe/ttcli | Apache-2.0 | e849c75b8d529f17d99ea5b1f18aeb37c31d181f | Java 25. |
| https://github.com/miguno/java-docker-build-tutorial | Apache-2.0 | 608cef7137d93fc956413bf5bfce6f97fc9ddb18 | Java 22. |
| https://github.com/rajadilipkolli/my-spring-boot-experiments (httpClients/boot-restclient) | MIT | 2fd2a3ea4a2bcb6a56a9310cc6422a402b0e9110 | Java 25. Most other modules of this repo use Testcontainers. |
| https://github.com/sivaprasadreddy/modern-spring-boot | MIT | b0a299d8c9b665422ac4563392c91344f7a1cc6c (HEAD, 3.5.4) | Java 24. |
| https://github.com/sivaprasadreddy/spring-realworld-conduit-api | MIT | fda6a7d2e590de6c5e7e48753df0d64bf27a7659 | Build needs Docker: Testcontainers jOOQ codegen plugin runs at generate-sources. |
| https://github.com/terrestris/shogun | Apache-2.0 | c5166983b6f2ae225f2ff3970af49e76992cff13 | Baseline RED: 244 run, 100 errors - context load fails (pom uses Testcontainers; likely database container). |
| https://github.com/jhipster/jhipster-sample-app | Apache-2.0 | 87cea5d16486d219a97c8d5bec09559390ee2e67 (upgrade 3991c9ca29788c033b49d2a21efb07ccbcd90e96) | Baseline RED before tests: `npm install` (frontend-maven-plugin) fails in sandbox; integration tests also need Testcontainers PostgreSQL. |
| https://github.com/giraone/cam-recorder-timelapse (server) | Apache-2.0 | 693d9079043c56ba7e3b1f8d1ba6d5d23e761f1f | Unresolvable SNAPSHOT dependency `imaging-kit:2.1.0-SNAPSHOT`. |
| https://github.com/kagetech/event-store | BSD-2-Clause | 5d10e22537db815432808207520599e021560728 | Not run: tests built on Testcontainers (Kafka/Postgres, 73 references). |
| https://github.com/sivaprasadreddy/spring-modular-monolith | Apache-2.0 | b7c68f47ef54b65978c7d2162d5345a35620e1e7 | Not run: all 7 test classes use Testcontainers (Postgres, RabbitMQ). |
| https://github.com/balprab24/fantasy-kai (backend) | MIT | 686bd78b414992316b82920b972b51f3844b1cf0 | Not run: 12 of 16 test classes use Testcontainers (Postgres/Redis). |
| https://github.com/swedenconnect/test-my-eid | Apache-2.0 | 37de815ca2041431af2df7c6fa15aad76ab5d28e | No tests. |
| https://github.com/wanghl314/spring-boot-admin-demo | MIT | fd6c507decec04bcee9f3d6f19ca13988260198c | No tests; 183 LOC. |
| https://github.com/Genc/spring-boot-boilerplate | Apache-2.0 | 3e76ba47f7e0a8618318a776400f0fa885538404 | No tests. |
| https://github.com/mpalourdio/SpringBootAngularHTML5 | MIT | 01404b25c50936179151ebcca074b363178a2c1a | 1 test class (too few tests). |
| https://github.com/makunet/maku-boot | Apache-2.0 | 740d4dc4cdf1a00ce46990717b45902b079c9792 | 2 test classes for 24k LOC; needs MySQL/Redis. |
| https://github.com/springdoc/springdoc-openapi-demos | Apache-2.0 | a8a8f047d21cac9c5073919838fd6c971ca3608c | 1 test class across 22 demo modules. |
| https://github.com/javastacks/spring-boot-best-practice | Apache-2.0 | ec0b74f2eb6d895c824cd84fe72dfae178176398 | 40-module collection of small demos with 12 test classes; many need Redis/Mongo/Elasticsearch/RabbitMQ. Not run. |
| https://github.com/OHSU-OCTRI/omop-annotator | BSD-3-Clause | 065358a7d3652f86ca6f9ac2c698cff04721c51e | 2 test classes (too few tests). |
| https://github.com/microsoftgraph/java-spring-webhooks-sample (graphwebhook) | MIT | c1f74ad13e4a1694db801239fb93026f14f5063f | 1 test class. |
| https://github.com/mhalbritter/todo-app-spring | Apache-2.0 | 05db936b6dd9e23bc33c5092f88f1f04c83017f0 | No tests. |
| https://github.com/arachan/JasperReportsBoot | Apache-2.0 | 4e81450eb72272c4846823e6f93ab5611d13e760 | 77 LOC, 1 test class. |
| https://github.com/spring-guides/tut-rest | none detected by GitHub API | 20932b72f543c662dca493e1029972dfe6723587 (3.5.16) | Licence: `gh api` returns no SPDX id. |
| https://github.com/odrotbohm/spring-restbucks (server) | none detected | 71530ea86ed0ebdbb561f2535343d392e45b716e | Licence not detected; also upgraded 3.5.0 -> 4.0.0-SNAPSHOT. |
| steve192/opencookbook-apiserver, nandyala/osiv-demo, TakuyaFukumura/todolist, TakuyaFukumura/barkeeper, jchaplin2/trackzilla, dboeckli/spring-6-reactive-mongo, gtiwari333/spring-boot-blog-app, gtiwari333/spring-boot-web-application-seed | none | - | No licence (all had a 3.5.x -> 4.x upgrade). |
| https://github.com/vaadin/flow-crm-tutorial | Unlicense | - | Licence not in allowed list (also npm frontend build). |
| https://github.com/datagov-cz/ismd-validator-backend | EUPL-1.2 | - | Licence not in allowed list. |
| https://github.com/spring-petclinic/spring-petclinic-graphql | NOASSERTION | - | Licence unclear; backend pom on Boot 3.2. |
| https://github.com/spring-projects/spring-data-examples | Apache-2.0 | aba2c67f98f1a87ff6589ba2d9067b2813043559 | Never on a 3.5.x GA (3.5.0-RC1 -> 4.0.0-SNAPSHOT); most modules need stores. |
| spring-petclinic/spring-petclinic-terminal, spring-petclinic/spring-petclinic-modulith | Apache-2.0 | - | Share spring-petclinic's history: same 3.5 -> 4 commit (duplicates of the dev fixture). |
| spring-petclinic/spring-petclinic-data-jdbc, spring-petclinic/spring-petclinic-microservices, wimdeblauwe/error-handling-spring-boot-starter, danvega/resttemplate-to-restclient, sivaprasadreddy/spring-blog-api, danvega/beansprout, stephen-masters/buspass-ws | various | - | No 3.5.x parent anywhere in the root pom's first-parent history (went from <= 3.4 to 4.x, or other build layout). |
| devondragon/SpringUserFramework, Netflix/genie, zapek/Xeres, mnbenefits/shiba and similar | - | - | Gradle or no Boot parent in a pom. |

## Notes and uncertainties
- **Sandbox constraints dominate rejections.** Sandbox JDK is 21 (projects on Java 22/24/25 fail at compile), Maven is 3.x (Maven 4 POMs fail),
  Testcontainers has no Docker, and `npm install` does not work. Maven Central downloads do work.
- **Jackson coverage is weak (1 of 9).** Several Jackson-heavy repos (navikt/basta, piratusss/Teryt, FAIRDataPoint, EduCore, jhipster) failed for
  the reasons above. navikt/basta is the closest miss: one Testcontainers test out of 289.
- "Upstream Boot 4 commit" is detected from the pom's parent version on the first-parent history. For spring-petclinic, spring-addons and
  petclinic-rest the first 4.x step was a milestone (4.0.0-M1/M3) or a merge commit; the pinned commit is the first parent of that commit.
  For netzgrafik the upgrade is a Dependabot bump PR, not a hand-written migration.
- spring-addons and hawkbit are multi-module; the baseline ran from the repo root. spring-addons is mostly a library with samples.
- hawkbit's 68 skipped tests are skipped by the project itself; I did not check each one.
- hugoalves-dev/SpringBoot-JobApplyTracker and terrestris/shogun failed with context-load errors. The ferryman log keeps only the last 40 lines,
  so the root cause (probably Testcontainers) is a guess.
- Nothing was pushed or opened upstream.
