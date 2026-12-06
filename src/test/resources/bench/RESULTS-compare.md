## 2026-12-03 → Ferryman 0.2.0 on the same apps

Recipe + Ferryman on the tuning apps that ran in both: the run of `2026-12-03` and this run. Apps whose baseline was red, or that failed before the upgrade, in either run are left out of the counts.

ebsconet was heldout in 2026-12-03 and is a tuning app now, so it counts as tuning in both columns.

| Apps | Green: 2026-12-03 | Green: Ferryman 0.2.0 | Compiling: 2026-12-03 | Compiling: Ferryman 0.2.0 | Median cost: 2026-12-03 | Median cost: Ferryman 0.2.0 | Median time: 2026-12-03 | Median time: Ferryman 0.2.0 |
|---|---|---|---|---|---|---|---|---|
| Tuning (3) | 33% (1/3) | 67% (2/3) | 67% (2/3) | 67% (2/3) | US$0.43 | US$0.10 | 3m 23s | 2m 0s |

| App | 2026-12-03 | Ferryman 0.2.0 | Change | Kept patches: 2026-12-03 | Kept patches: Ferryman 0.2.0 | Cost: 2026-12-03 | Cost: Ferryman 0.2.0 |
|---|---|---|---|---|---|---|---|
| ebsconet | BLOCKED, doesn't compile | GREEN, 10/10 tests | better |  | BUILD_CONFIG 2 | US$0.43 | US$0.40 |
| messaging-lib | PARTIAL, 38/46 tests, 1 failing | BLOCKED, doesn't compile, 10/10 tests | worse | JACKSON_3 5 |  | US$1.50 | US$0.10 |
| spring-jwt | GREEN, 14/14 tests | GREEN, 10/10 tests | same | MODULE_RELOCATION 1 | MODULE_RELOCATION 1 | US$0.07 | US$0.05 |

Change compares the end state: green, then compiling, then upgraded but not compiling, then not upgraded. Two runs that end the same way can still differ in what they fixed.

