# Recorded pom.xml files

Real pom.xml files after the OpenRewrite recipe, used by the PomGuard tests.

- `build-config-after-recipe.xml`: the `build-config` fixture (this repository).
- `promregator-after-recipe.xml`: [promregator](https://github.com/promregator/promregator) (Apache License 2.0)
  at commit used in `bench/apps.yaml`, after the recipe of the 2026-12-03 bench run. Its `kotlin-maven-plugin` has
  `<arg>-Xjsr305=strict -Xopt-in=kotlin.RequiresOptIn</arg>`, which Kotlin 2.4.21 rejects
  (`maven-output/promregator-kotlin-args.txt`); one `<arg>` per flag, same flags in the same order, gets past the
  Kotlin compile (`promregator-kotlin-args-split.txt`).
- `kotlin-app-after-recipe.xml`: the `kotlin-app` fixture (this repository) after the recipe.
