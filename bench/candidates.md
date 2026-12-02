# UpgradeBench candidates: Spring Boot 3.5 -> 4.x (Maven)

Two search rounds (2026-12-02 and 03) checked about 105 repos; every candidate's baseline ran in the Ferryman sandbox
(JDK 21, Maven 3.9, no Docker, no npm). Pinned commits, Boot versions, licences and several upgrade commits were
spot-checked with the GitHub API. The three "with test excludes" apps were re-checked with `ferryman bench`'s own
`exclude_tests` (recipe-only, no model calls): all baselines green (basta 286 tests executed, banking-system 60,
student-mgmt 122), and the recipe leaves compile errors in each (13, 1, 2).

## Suggested pick: 20 apps, 5 heldout

A starting point for your choice, not a decision. Mix: 8 small, 9 medium, 3 large (only 3 large apps qualified).
Jackson customisation: 6 (oebs-fullmakt, messaging-lib, jag-scss, pcss-criminal, basta, hawkbit; jag-scss and
pcss-criminal share one bcgov template). Security config: 13. Upstream Boot 4 commit: 15.
Left out: petclinic and petclinic-ai (petclinic is the development fixture), the second and third navikt OEBS and
the other bcgov repos (same templates), and the libraries common-lib, nplusone-guard and hi-sql.

| id | size | features | upstream | exclude_tests | suggested heldout |
|---|---|---|---|---|---|
| spring-jwt | small | security, jpa | none | | |
| cron-validator | small | web, thymeleaf, amqp, quartz | none | | |
| kfz | small | web | yes (merge) | | yes |
| oebs-fullmakt | small | jackson (Jackson2ObjectMapperBuilderCustomizer), jpa | yes (Dependabot) | | |
| messaging-lib | small | jackson (StdDeserializer module); library | yes | | |
| ebsconet | small | web, jpa, cache, OpenAPI codegen (FOLIO) | yes | | yes |
| emerald | small | security | none | | |
| banking-system | small | security, jpa, redis, Flyway | none | BankingSystemApplicationTests | |
| petclinic-rest | medium | security, jpa, codegen | yes | | |
| promregator | medium | security, thymeleaf | yes | | |
| netzgrafik | medium | security, oauth2 resource server, jOOQ | yes (Dependabot) | | yes |
| swim-dispatch | medium | messaging (Spring Cloud Stream), jpa | yes | | yes |
| jag-scss | medium | jackson, security, SOAP | yes | | |
| pcss-criminal | medium | jackson, security (AntPathRequestMatcher) | yes | | |
| efm-kosmos | medium | webflux, mail | yes | | |
| octri-auth | medium | security; library | yes | | |
| student-mgmt | medium | security, jpa | none | StudentManagementSystemApplicationTests | |
| basta | large | jackson, security, jpa | yes | DatabaseScriptsTest | |
| spring-addons | large | security (servlet + reactive); library + samples | yes (milestone) | | |
| hawkbit | large | jackson, security, jpa | yes | | yes |

Pinned commits and details are in the round tables below. Kept as two rounds so each says how it was searched.

## Round 1

For choosing the apps in `bench/apps.yaml`. Pinned commits, Boot versions and licences were spot-checked with the
GitHub API (petclinic, promregator, swim, spring-jwt, hawkbit); upgrade commits for petclinic, swim and hawkbit too.

Researched 2026-12-02. Each baseline was run with `ferryman run --baseline-only --timeout 20m <project>`
(sandbox: `mvn -B -ntp verify`, JDK 21, Maven 3.x, no Docker for Testcontainers, npm registry not reachable).
LOC = lines of all `*.java` under `src/` (main + test) of the module path. "Upstream Boot 4 commit" = first commit on the
default branch's first-parent history whose pom moved the `spring-boot-starter-parent` from 3.5.x to 4.x; the pinned
commit is its first parent (still 3.5.x), unless noted.

Result: **9 qualifying candidates** (target was 25-30). I stopped after checking about 45 repos in depth (more than the ~35 cap),
because most failed for sandbox reasons (Java 22-25, Testcontainers, private/SNAPSHOT deps, npm). See notes at the end.

### Qualifying candidates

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

### Rejected repos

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

### Notes and uncertainties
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

## Round 2

Researched 2026-12-03. Same method as round 1 (`bench/candidates.md`): every baseline was run with
`ferryman run --baseline-only --timeout 20m <module>` (sandbox `mvn -B -ntp verify`, JDK 21, no Docker, no npm).
LOC = lines of all `*.java` under `src/` (main + test) of the module path. "Upstream Boot 4 commit" = first commit on
the default branch's first-parent history whose pom moved `spring-boot-starter-parent` from 3.5.x to 4.x; the pinned
commit is its first parent. "none" = the default branch is still on 3.5.x; pinned to the latest commit that changed the pom.
Size: small < 3,000 LOC, medium 3,000-20,000, large > 20,000.
Repos already listed in round 1 were skipped. About 60 repos were checked in depth (cloned and inspected), 44 baselines run.

Exclude runs ("qualifies with test excludes") were verified by committing, on a local throw-away branch of a scratch
clone, a `.mvn/maven.config` with `-Dsurefire.excludesFile=/work/.mvn/bench-excludes.txt` (lines like
`**/DatabaseScriptsTest.java`), then re-running the baseline. This keeps surefire's default includes, so the counts match
what a per-app surefire exclude list will give. Nothing was pushed.

### (a) Qualifying candidates (baseline GREEN as-is)

| id | repo | licence | pinned commit (3.5.x) | module path | size (Java LOC) | features | upstream Boot 4 commit | baseline (run / fail / skip / time) | why it fits |
|---|---|---|---|---|---|---|---|---|---|
| cron-validator | https://github.com/syedhisham41/cron-validator | MIT | 8ee5a8b08fe872e3d6fa6d8ab31bb8cffd8aff22 (3.5.8, HEAD) | . | small, 1,705 | web, thymeleaf, amqp, quartz, actuator | none | GREEN 91 / 0 / 0 / 8s | Small app with many fast tests; AMQP + Quartz starters. |
| kfz | https://github.com/MDecker-MobileComputing/Maven_SpringBoot_KfzUnterscheidungszeichen | BSD-3-Clause | 4e8a4b975298dfcd25bb5d15818c93d77b877490 (3.5.8) | . | small, 1,240 | web only (REST), MockMvc tests | ecc9ce711479d7e209cf45280706c532260a1a64 (-> 4.0.6; a merge commit, the pin is its first parent) | GREEN 32 / 0 / 0 / 9s | Smallest web app; good smoke case with a reference upgrade. |
| oebs-fullmakt | https://github.com/navikt/oebs-fullmakt-godkjenning | MIT | 99541419a98e80029fb07ff3191f211a48c18eea (3.5.9) | . | small, 1,516 | web, data-jpa, actuator; **Jackson: `Jackson2ObjectMapperBuilderCustomizer` @Bean in `JacksonConfig`** (disables `ACCEPT_SINGLE_VALUE_AS_ARRAY`, sets time zone) | 43915a8b9408013e78bf65385821c9ed551d4236 (-> 4.0.6, Dependabot bump) | GREEN 42 / 0 / 0 / 9s | Small real government service with the Jackson 2 customizer that Boot 4 renames (`JsonMapperBuilderCustomizer`). |
| oebs-digihot | https://github.com/navikt/oebs-digihot-api | MIT | 6800b156fae7eeb0203c090b899170ae094101a6 (3.5.9) | . | small, 2,695 | web, data-jpa, actuator; **Jackson: same `Jackson2ObjectMapperBuilderCustomizer` @Bean as oebs-fullmakt** | 9dc2280dc8bfc24ff9fc19183f99a03295df9b0f (-> 4.0.6, Dependabot bump) | GREEN 79 / 0 / 0 / 21s | Same team/template as oebs-fullmakt but bigger; pick one of the two if you want to avoid near-duplicates. |
| messaging-lib | https://github.com/OHSU-OCTRI/messaging-lib | BSD-3-Clause | 9e1cd0e4dec1fabe6580fc23319e7746dc066565 (3.5.16) | . | small, 2,314 | mail, Twilio SDK; **Jackson: `TwilioPhoneNumberDeserializer extends StdDeserializer<PhoneNumber>`, registered via `SimpleModule` on an ObjectMapper in `TwilioHelper`** | 879d631410ade0a759252c44b0a47258f1333aff (-> 4.0.9, PR #52) | GREEN 46 / 0 / 0 / 6s | Custom deserializer that must move to Jackson 3 (`tools.jackson`) types. It is a library (auto-config), not an app. |
| ebsconet | https://github.com/folio-org/mod-ebsconet | Apache-2.0 | 6a426e8b442123cd365a43566c55130613f8d658 (3.5.6) | . | small, 2,250 | web, data-jpa, cache, validation, actuator, folio-spring-base, OpenAPI generator, WireMock tests | c8b789c8cdccb600055a5f83416819940738f6ee (-> 4.0.2, "[MODEBSNET-93]: Upgrade module to SpringBoot4.0", PR #120) | GREEN 56 / 0 / 0 / 1m 4s | Hand-written upstream upgrade PR; the only FOLIO module whose pre-upgrade commit still resolves (others need folio-spring-base 10.0.0-SNAPSHOT). |
| emerald | https://github.com/RomanGulevatiy/emerald | MIT | 9cc70f652aad2d984142d9fa294d821f4e81cc7e (3.5.14, HEAD) | . | small, 2,065 | web, data-jpa, data-redis, jdbc, validation, actuator, **security (SecurityFilterChain)** | none | GREEN 28 / 0 / 0 / 9s | Small Security app (only 4 test classes, 28 tests). |
| kf-app-eai | https://github.com/it-at-m/kf-app-eai | MIT | 478b5f3a4fa41c38e8b2ee8d7c19dc332024b252 (3.5.5, HEAD) | . | small, 2,394 | web, data-jdbc, data-jpa, actuator, **security + oauth2-resource-server (SecurityFilterChain)** | none | GREEN 13 / 0 / 0 / 13s | City of Munich service; resource-server Security in a small app. |
| common-lib | https://github.com/OHSU-OCTRI/common-lib | BSD-3-Clause | 5a58776684b7a26d0c30142a10c71f90b3411fcf (3.5.16) | . | medium (borderline), 3,001 | web, data-jpa, mustache, validation; direct `new ObjectMapper()` only | c4a8bf7276e1fc7d023a42a56bff1fc89f60aed2 (-> 4.0.9, "Upgrade to Spring Boot 4 and Java 21", PR #66) | GREEN 49 / 0 / 0 / 9s | Library with a hand-written upstream upgrade; 1 line over the small limit. |
| jag-scss | https://github.com/bcgov/jag-scss | Apache-2.0 | bf3c24163569d0b31a461bdd9a3c0325ab0d6b8a (3.5.15) | . (root, 2 poms) | medium, 3,122 | web, web-services (SOAP), actuator, **security (SecurityFilterChain)**; **Jackson: `@Primary ObjectMapper` @Bean in `SoapConfig` with a `SimpleModule` registering custom `InstantSerializer`/`InstantDeserializer` (extend `JsonSerializer`/`JsonDeserializer`), used by a custom `MappingJackson2HttpMessageConverter`** | 99d35ab85ad72b26f06fa250817ec0bf12dab8de (-> 4.1.1, merge of PR #156) | GREEN 44 / 0 / 0 / 19s | Best Jackson case found: custom mapper bean + (de)serializers + message converter, plus Security. |
| pcss-criminal | https://github.com/bcgov/jag-pcss-criminal | Apache-2.0 | 95b2d3418850294194f0b85a3a6b885413736e8e (3.5.12) | . (root, 5 poms) | medium, 7,338 | same template as jag-scss: SOAP, **SecurityFilterChain using `AntPathRequestMatcher`** (removed in Security 7), **Jackson: ObjectMapper @Bean + SimpleModule with Instant (de)serializers** | a0ebb0106562d9cbd0c4f33b44e1dfdd8e7c629d (-> 4.0.10, merge of PR #267, 2026-12-01) | GREEN 77 / 0 / 0 / 17s | Multi-module; adds the `AntPathRequestMatcher` removal. Same template as jag-scss. |
| oebs-api-ve | https://github.com/navikt/oebs-api-ve | MIT | 1672b7f661f19717949a548280e09157c7584f74 (3.5.9) | . | medium, 4,038 | web, webflux, data-jpa, actuator; **Jackson: same `Jackson2ObjectMapperBuilderCustomizer` as oebs-fullmakt** | a1cf2968ca242e72b8ae356044a0432344d9c80d (-> 4.0.6, Dependabot bump) | GREEN 86 / 0 / 0 / 22s | Third member of the navikt OEBS family; medium-size variant. |
| personhendelse-oebs | https://github.com/navikt/personhendelse-consumer-oebs | MIT | 4693b57698a67191f62bae192d731307068ba0b8 (3.5.9) | . | medium, 5,167 | web, data-jpa, quartz, actuator; Kafka consumer | b24a0423aa9175f810bc8a9fc895eaa2b5d869e1 (-> 4.1.0, Dependabot bump) | GREEN 148 / 0 / 0 / 40s | Kafka + Quartz service, many tests, straight to 4.1. |
| tilsagnsbrev | https://github.com/navikt/tiltak-tilsagnsbrev | MIT | c583ded0d9cf482b84a6b3d2778cf49f45ecdc5b (3.5.9, HEAD) | . | medium, 4,041 | web, data-jpa, aop, cache, validation, actuator; direct ObjectMapper use | none | GREEN 69 / 0 / 16 / 1m 8s | 16 tests are skipped by the project itself (`@Disabled`), not by the sandbox. |
| efm-kosmos | https://github.com/felleslosninger/efm-kosmos | BSD-3-Clause | e7cec5efc21a7ce93e2a6f7a50b5c78ceef7d59a (3.5.16) | . | medium, 4,395 | webflux, mail, validation, json; YAML ObjectMapper (no bean customisation) | 1872e7275c658902e907a4ccb14b284304cd13ce (-> 4.1.1, "Oppgradera Kosmos til Spring Boot 4", PR #200) | GREEN 100 / 0 / 1 / 46s | Reactive (WebFlux) app with a hand-written upstream upgrade. |
| nplusone-guard | https://github.com/laipan009/nplusone-guard-spring-boot-starter | MIT | 0cb633d8f9181e933ae44f415ea5673167b80b37 (3.5.16, HEAD) | . | medium, 3,644 | Boot starter (auto-config) on data-jpa/Hibernate, web | none | GREEN 211 / 0 / 0 / 12s | Auto-configuration library touching Hibernate internals (Hibernate 7 in Boot 4). |
| feedback-viewer | https://github.com/cds-snc/dto-feedback-viewer | MIT | 6591ad2f507f3f65711bc9e4a9c091c25af5c523 (3.5.16, HEAD) | . | medium, 10,471 | web, thymeleaf, data-jpa, data-mongodb (mocked in tests), cache, validation, actuator, **security (SecurityFilterChain)** | none | GREEN 72 / 0 / 0 / 9s | Government of Canada app; Security + Mongo + JPA. |
| hi-sql | https://github.com/babyblue94520/hi-sql | Apache-2.0 | 46abf7d9c7cf55721587655ad9b45d9b3b4de1e9 (3.5.16, HEAD) | . | medium, 9,030 | library on jdbc + data-jpa (H2 tests) | none | GREEN 163 / 0 / 0 / 52s | SQL helper library; JPA/Hibernate API surface. |
| octri-auth | https://github.com/OHSU-OCTRI/authentication-lib | BSD-3-Clause | ac35befc671c7544fc49e11dc8cb5efc98bde2e2 (3.5.16) | . (root, 3 poms) | medium, 11,916 | **security (SecurityFilterChain, form login + SAML2)**, data-jpa, mustache, mail, validation, actuator | 84d7c9ff59ec2eb61f660d9bf1de5fa862417ce3 (-> 4.0.9, "Upgrade to Spring Boot 4 and Java 21", PR #108) | GREEN 88 / 0 / 0 / 53s | Heavy Security (SAML) library + sample app with a hand-written upstream upgrade. |

Same-template alternates (bcgov "jag" SOAP services; all GREEN, all with the Jackson ObjectMapper bean + Instant (de)serializers;
no upstream Boot 4 commit). Use at most one or two of these besides jag-scss / pcss-criminal, they are near-duplicates:

| id | repo | licence | pinned commit | module path | size (Java LOC) | features | upstream | baseline |
|---|---|---|---|---|---|---|---|---|
| jag-ccd | https://github.com/bcgov/jag-ccd | Apache-2.0 | 716cd28ad78836b20be39730ea9234794f92a21d (3.5.0, HEAD) | . (7 poms) | medium, 6,285 | SOAP, SecurityFilterChain, Jackson mapper bean + Instant (de)serializers | none | GREEN 75 / 0 / 0 / 19s |
| jag-jci | https://github.com/bcgov/jag-jci | Apache-2.0 | c6133801c4f5c6b098f63b2ccec71b0334b066b6 (3.5.14, HEAD) | . (10 poms) | medium, 8,289 | same | none | GREEN 87 / 0 / 0 / 21s |
| jag-icon-2 | https://github.com/bcgov/jag-icon-2 | Apache-2.0 | 25cad817d70dc82848b501e7716b63be164e0c55 (3.5.16, HEAD) | . (11 poms) | medium, 12,189 | same + amqp | none | GREEN 125 / 0 / 0 / 57s |
| jag-cmsint-pac | https://github.com/bcgov/jag-cmsint-pac | Apache-2.0 | e171663dcbb66ad66ef37a060319a0fa4e137683 (3.5.16, HEAD) | . (6 poms) | medium, 3,618 | SOAP, amqp, Instant (de)serializers + custom Jackson message converter on a RestTemplate; no Security | none | GREEN 68 / 0 / 0 / 15s |

#### Counts (main table, 19 rows; alternates not counted)
- By size: **small 8** (cron-validator, kfz, oebs-fullmakt, oebs-digihot, messaging-lib, ebsconet, emerald, kf-app-eai), **medium 11**, large 0.
- Real Jackson customisation: **6** (oebs-fullmakt, oebs-digihot, oebs-api-ve [customizer bean, one template], messaging-lib [StdDeserializer + SimpleModule], jag-scss, pcss-criminal [ObjectMapper bean + SimpleModule + (de)serializers]); 4 distinct patterns/families. +4 more in the bcgov alternates, +basta and biking2 below.
- Spring Security (SecurityFilterChain): **6** (emerald, kf-app-eai, jag-scss, pcss-criminal, feedback-viewer, octri-auth). +3 in the bcgov alternates, +all 3 rows of the excludes table.
- With an upstream Boot 4 commit: **12** (kfz, oebs-fullmakt, oebs-digihot, messaging-lib, ebsconet, common-lib, jag-scss, pcss-criminal, oebs-api-ve, personhendelse-oebs, efm-kosmos, octri-auth). Not Dependabot bumps: ebsconet, messaging-lib, common-lib, efm-kosmos, octri-auth, jag-scss, pcss-criminal, kfz.

### (b) Qualifies with test excludes

| id | repo | licence | pinned commit (3.5.x) | module path | size (Java LOC) | features | upstream Boot 4 commit | baseline as-is | exclude | baseline with exclude (verified) | why it fits |
|---|---|---|---|---|---|---|---|---|---|---|---|
| basta | https://github.com/navikt/basta | MIT | 78df1c157e2c63744d7af033611c15aec32d80d5 | . | large, ~23,000 (round 1 figure) | web, data-jpa, security (SecurityFilterChain), Jackson customisation (round 1) | d8bdb50594122794cc6c61d79ee14081fc209eb3 | RED 289 / 0 fail / 1 err / 2 skip | `DatabaseScriptsTest` (no.nav.aura.basta.persistence.DatabaseScriptsTest) - Testcontainers, "Could not find a valid Docker environment". 1 of 43 test classes (2%). | **GREEN 288 / 0 / 2 / 2m 4s** | Large Jackson + Security app with upstream upgrade; closest round-1 miss. |
| banking-system | https://github.com/Muhaimin-Mukammel/Banking-System | Apache-2.0 | 8baa8b53471d906ef448be0999e954824910fd12 (3.5.16, HEAD) | . | small, 2,934 | web, data-jpa, data-redis, Flyway, validation, **security (SecurityFilterChain)** | none | RED 61 / 0 / 1 / 0 | `BankingSystemApplicationTests` - `contextLoads` needs PostgreSQL on localhost:5332 (Flyway). 1 of 11 classes (9%). | **GREEN 60 / 0 / 0 / 7s** | Small Security app. |
| student-mgmt | https://github.com/SagarKirtakar/student-management-system | Apache-2.0 | 54c07dfae80ae595dc10ff49f71949346afde8f9 (3.5.16, HEAD) | . | medium, 6,334 | web, data-jpa, validation, **security (SecurityFilterChain)** | none | RED 123 / 0 / 1 / 0 | `StudentManagementSystemApplicationTests` - `contextLoads` needs MySQL on localhost:3306. 1 of 9 classes (11%). | **GREEN 122 / 0 / 0 / 7s** | Security app with many unit tests. |

#### Round-1 repos re-examined
- **navikt/basta**: qualifies with excludes (above).
- **piratusss/Teryt** (80af37df48501c6f1da8186dbe94b3e1efb84b7d): does **not** qualify. 17 of 29 test classes fail (59%): all 16 `*TestIT` classes extend Testcontainers base class `BaseIT`, and `BorderControllerTest` also touches `BaseIT`. Only 48 of 138 tests pass.

### (c) Rejected repos

| repo | licence | pinned / checked commit | reason |
|---|---|---|---|
| https://github.com/michael-simons/biking2 | Apache-2.0 | b4f3c1a9a88a5c8ae025e2de6801a7584778446b (3.5.7) | Near miss (Jackson customizer bean + Security, 12,963 LOC). RED 132 run / 11 err: `TracksControllerTest` needs the `gpsbabel` binary. Excluding it is **not enough**: then the JaCoCo coverage check fails, and with `-Djacoco.skip=true` the jQAssistant plugin (embedded Neo4j) fails. GREEN (124 tests) only with `TracksControllerTest` excluded plus `-Djacoco.skip=true -Djqassistant.skip=true`. Usable only if the bench allows extra skip properties. |
| https://github.com/pig-mesh/excel-spring-boot-starter | Apache-2.0 | 77fef698b353f44c62882291a4072e25b9b01ffb (upgrade 8fc8ddf9166f637d340b7e31ef551b29082fbfc5) | GREEN 6 / 0 / 0 / 6s, but only 6 tests, and the upstream upgrade also swaps the Excel engine (EasyExcel -> Apache Fesod), so the reference diff is not a pure Boot upgrade. Keep as a weak spare. |
| https://github.com/RomanGulevatiy/team-sprint | Apache-2.0 | 57869cbe5cc32b08515a1c370e1a80814316c5e9 | RED 55 / 3 err: contextLoads needs a DB, and `UserServiceImplTest` is broken (NPE, unverified account) - real test bugs. |
| https://github.com/erdkash1/Ecommerce | MIT | ba846f621bcf7b18eb883a6ee318091663bee089 | RED 18 / 9 err: contextLoads (DB/Redis) + `SwaggerUITest` needs Selenium browser; 2 of 6 classes (33%). |
| https://github.com/navikt/veilarbdirigent | MIT | 6965ce965e53b2df3b00659a03a5fbab810f3375 (upgrade 118a1403) | RED 12 / 1 err: `TaskRepositoryTest` needs embedded-postgres binaries; 1 of 5 classes (20% > 15%), and only 11 tests would remain. |
| https://github.com/navikt/veilarboppgave | MIT | 444ab983d16a23cab59bf91b1d3f637883aa7395 (upgrade 84c4f1e1) | RED 25 / 4 err: 3 classes use Testcontainers `PostgresContainer` (20%). |
| https://github.com/e-gov/GovSSO-EndUserSelfService | MIT | a82a228ad99282f0984f5a9edb033d3e710adbc7 | RED 18 / 4 err: tests need generated keystores (`session.localhost.keystore.p12`) from a setup script. |
| https://github.com/e-gov/GovSSO-Session | MIT | b917ebf3b024a9f01d97c2f3be68e51081f7c607 (upgrade a5871bdd25267ca88b81fc390a9ce0ed6c278f0c) | RED 123 / 23 err / 34 skip: same missing generated keystores; 22 of 45 classes. |
| https://github.com/e-gov/TARA-GovSSO-InProxy | MIT | ff4df1996815943cf2308b65567946fa75b6c101 | RED 33 / 19 err: same keystore issue. |
| https://github.com/e-gov/eIDAS-SpecificProxyService | MIT | b3493584eae3218892d05098416de637af05714b | `eu.eidas:eidas-commons:2.8.2` not on Maven Central. |
| https://github.com/folio-org/mod-mosaic | Apache-2.0 | 0077dc0e17ce63b52f591028de582834bb7ab3a6 | Unresolvable `folio-spring-base:10.0.0-SNAPSHOT` (had a custom ObjectMapper @Bean). |
| https://github.com/folio-org/edge-dematic | Apache-2.0 | e2204bd70dad75a64dff2528571470bae3c5fb30 | Same SNAPSHOT dependency. |
| https://github.com/folio-org/mod-notes | Apache-2.0 | 645e10c6d5874d098f254c732738828ba936893e | Same SNAPSHOT dependencies (folio-spring-base, folio-spring-cql). Other FOLIO modules in the search had no 3.5.x commit or Testcontainers. |
| https://github.com/felleslosninger/efm-common | BSD-3-Clause | 72e8672ac36402938cbac7982e836189634f98b4 | Dependency from GitHub Packages (401). Had strong Jackson (custom Module, serializers). |
| https://github.com/bcgov/jag-pcss-common | Apache-2.0 | 58202936d2acab64d34c9e50558295774feb9169 | RED 58 / 5 err: `ReportsControllerTests` needs env var `BASIC_AUTH_USER`; the module failure also stops later modules. |
| https://github.com/openanalytics/shinyproxy | Apache-2.0 | 2ca140d91a3c20be97f0c0486ef1adf795baa8dd | RED 44 / 7 fail / 6 err: 7 of 11 test classes need a container backend (Docker). |
| https://github.com/navikt/dokdistdpo | MIT | 39cbfa367b0543919d5aaef96f41e51e41ade4c8 | maven-toolchains-plugin requires JDK 25. |
| https://github.com/userwanyong/codefreex | MIT | 7165bc66729a9b356cfee532ab775b23a9405512 | Private dependency `cn.wanyj.auth:auth-service-api:1.1` (had a Jackson customizer + SimpleModule). |
| https://github.com/kalayciburak/auth-service | MIT | b0d44c89ec4110340fa0a1430bb8441fb34aec7b | Unresolvable `common-jpa-package:0.0.1-SNAPSHOT`. |
| https://github.com/rahilsh/hotel-booking | Apache-2.0 | 300f46d2ebbc6e16ad2b4a9b0cb8cbcbbf9e6ee4 | No tests at the 3.5 commit. |
| yixinforu/ops-mind-agent, Mahasivam/ocpp_csms, fendoudebb/LiteNote, yangxj96/spectra-admin | Apache-2.0 / MIT | inspected at last 3.5.x commit | 0-1 real test classes (too few tests). |
| keveon/spring-data-jpa-demo, isopropylcyanide/Jwt-Spring-Security-JPA, jay-zhao1/mini-database-migration-service-java, yaseenmahdi/service-operations-platform, Goal651/vynqtalk-server | Apache-2.0 / MIT | inspected, not run | 3-5 small test files (< 410 test LOC); low test value. Not run for time. |
| Erudika/scoold | Apache-2.0 | be64344eca76a3dada7b539958e6b8d236a3aef1 | 19.6k LOC with 6 test files; not run. |
| sdrahnea/file-management-system, kairav7220/library-management-system-java, souzacef/payflow-guard, Shintesu/training-dashboard, joschonarth/spring-fit, OmarNizam/software-engineers-api-mcp, DiegoaARM/trackinvest-account-service, Kavin1129/homecloud, GoldenOwlAsia/java-template, EcjTn/room-booking-api, hyeonsangjeon/vertx-embedded-springboot, Dongmyung378/Event-Website, CaioLeo01/StockLite, wimdeblauwe/htmx-spring-boot, uct8086/java-harness, RoX-orion/im, tuanhiep/infra, Ahmed-Manai/User-Management-MS, rfresh2/2b2t.vc-discord, navikt/oebs-melosys-api, navikt/oebs-mainmanager-api, navikt/oebs-omada-api, e-gov/OCSP-CRL-Fallback, folio-org edge-caiasoft/edge-common-spring/edge-inn-reach/edge-fqm/mod-password-validator, swedenconnect/ca-signservice | various allowed | - | No 3.5.x parent in the root pom's first-parent history (went from <= 3.4 straight to 4.x). |
| Many code-search hits (e.g. HouXinyv/MeowDraw, yzcheng90/x-springboot, yuyuanweb/*, 1Panel-dev/CordysCRM, lamarios/SpendSpentSpent, wultra/powerauth-server, open-eid/SiVa) | none / GPL / AGPL / EUPL / NOASSERTION | - | Licence not in the allowed list. |

### Notes and uncertainties
- **Near-duplicate families.** navikt OEBS (oebs-fullmakt, oebs-digihot, oebs-api-ve) share the same `JacksonConfig`; bcgov jag-* share the
  same SOAP/Security/Jackson template. Counting each family once, the distinct Jackson-customisation cases are 3 in the main
  table (OEBS customizer, messaging-lib deserializer, bcgov mapper bean + serializers), plus basta (excludes table).
- The navikt OEBS and personhendelse upgrades are Dependabot parent bumps that compiled as-is upstream, so their reference diffs are
  tiny (they may also be easy cases for ferryman). The hand-written upgrades are listed in the counts.
- jag-scss's upstream commit is a merge of a "vulnerabilities spring update" PR; pcss-criminal's upgrade landed 2026-12-01 (very recent).
- kfz's upgrade commit is a merge commit; the pin is its first parent (3.5.8).
- messaging-lib, common-lib, octri-auth, nplusone-guard and hi-sql are libraries/starters rather than apps.
- tilsagnsbrev's 16 skipped tests and efm-kosmos's 1 skip are `@Disabled` in the project; I did not inspect each.
- The exclude verification uses `surefire.excludesFile` (and `failsafe.excludesFile`) pointing at `/work/...`, which assumes the
  sandbox mounts the module at `/work`. The bench's own exclude mechanism may differ; counts should match.
- The GitHub core API quota ran low mid-run; searches after that were limited to repos already found. The data above was all
  collected before or without the API (git clones).
