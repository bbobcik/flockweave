---
name: house-gradle-build
description: "House rules for Gradle builds. Use when editing build.gradle, settings.gradle, libs.versions.toml or build logic: Groovy DSL, catalog bundles, convention plugins, toolchains, Lombok, configuration cache."
---

# Maintain Gradle builds

## Layout

- Write `build.gradle` and `settings.gradle` in the Groovy DSL; do not introduce the Kotlin DSL.
- Run builds through the repository's Gradle wrapper, starting with the narrowest task of the touched module.
- Check `settings.gradle` before treating a directory as an active module.
- Declare repositories only in `settings.gradle` with `repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS`, and never add `mavenLocal()`.
- Keep module build files declarative: plugins, dependencies and module-specific configuration, with shared configuration in convention plugins named `<project>.<role>`.
- Before creating or changing convention plugins, custom tasks or generated sources, read [build logic](references/build-logic.md).

## Version catalog

- Declare every library, platform and plugin with its version in `gradle/libs.versions.toml` or the catalog the repository already uses.
- Share one `[versions]` entry among artifacts released together and reference it with `version.ref`.
- Group libraries that modules always use together in `[bundles]` and use `libs.bundles.<name>`.
- Import BOMs with `platform(libs.<name>.bom)` and omit the versions they manage.
- Write no `group:artifact:version` coordinates in build scripts; a rare approved exception carries a comment with its reason.
- Do not upgrade a dependency's major version as a side effect of other work.

## Java configuration

- Preserve existing toolchains and gates. For new projects target Java 25 through the toolchain; use an older release only where the target runtime requires it.
- Add Lombok through `io.freefair.lombok` or `compileOnly` plus `annotationProcessor` catalog entries, only in modules that use it.
- Add `compileOnly libs.jetbrains.annotations` where code uses `@Language`, `@Contract` or JetBrains nullness annotations.
- Respect the repository's stance on dependency locking, verification metadata and formatter tasks, and commit lockfile churn separately with an explanation.
- In new builds configure source checks (Checkstyle, Error Prone, NullAway) in a `<project>.code-quality` convention plugin that the Java convention plugin applies, and keep them inside `check`; see `house-code-checks`.
- Upgrade analysers in a change of their own, with their new findings fixed in it, never mixed with other dependency updates.
- For a published library with an API gate, compare its API with the last release in `check` (japicmp through `me.champeau.gradle.japicmp`) and fail on binary-incompatible changes outside a major version.
- Inspect packaged contents and verify the agreed artifact path and consumer runtime. A successful compilation alone cannot establish compatibility.
