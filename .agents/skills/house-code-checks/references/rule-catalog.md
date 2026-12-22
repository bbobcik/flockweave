# Rule catalog

House rules that a check enforces, and where a new project gets the check.
Inspect the project’s actual convention plugins, check configuration and tests before using these examples. Only configured checks are active.

## Java sources (Checkstyle, `config/checkstyle/checkstyle.xml`)

| Rule | Check |
| --- | --- |
| `final` on assigned-once locals and enhanced-for variables | `FinalLocalVariable` with `validateEnhancedForLoopVariable` |
| `var` only for a constructor call or a resource | `MatchXpath` id `RestrictedVar` |
| Braces on every body | `NeedBraces` |
| Single-type imports; order: other, `javax.*` and `java.*`, static | `AvoidStarImport`, `CustomImportOrder`, `UnusedImports` |
| Records instead of `@Data`, `@Value`, `@Builder` | `IllegalImport` id `LombokDataTypes` for the message; `flagUsage = error` in `lombok.config` also catches qualified names, `@SuperBuilder` and `@With` |
| AssertJ only; `@CsvSource` instead of `@ValueSource` | `IllegalImport` ids `AssertJOnly`, `CsvSourceRows` |
| `package-info.java`; Javadoc on public types and members | `JavadocPackage`, `MissingJavadocType`, `MissingJavadocMethod` (main sources only) |

## Compilation (Error Prone and NullAway, `<prefix>.code-quality`)

| Rule | Check |
| --- | --- |
| No `null` in new APIs | NullAway in JSpecify mode over the package root, main sources |
| Explicit locale for case conversion and locale-sensitive formatting, including numeric IDs | `StringCaseLocaleUsage`, `DefaultLocale` at error |
| Explicit zones | `JavaTimeDefaultTimeZone` at error |
| No compiler warnings | `-Xlint:all -Werror`, except annotation-processing notes and `serial` |
| JPA types filled after construction | NullAway exempts `@Entity`; `NullAway:ExternalInitAnnotations` adds `@Embeddable` and `@MappedSuperclass` |

Checkstyle and Error Prone skip `build/generated/`; javac lint still covers generated sources, so compile a generator whose output raises warnings in a module of its own.

## Structure (ArchUnit, `ArchitectureTest` per module)

| Rule | Rule field |
| --- | --- |
| Test names start with `should` | `testMethodsNameTheOutcome` |
| Time from an injected `Clock`; only the wiring class creates the system clock | `timeComesFromAnInjectedClock` |
| `Optional` only as a return type | `optionalIsNotAField`, `optionalIsNotAParameter` |
| Constructor injection only | `dependenciesArriveThroughConstructors` |
| No package cycles in production code | `packagesAreFreeOfCycles` |
| Every Java module has an `ArchitectureTest` | `requireArchitectureTest` task in `<prefix>.java`, part of `check` |
| Spring layers: transport, application, domain, persistence | `layersDependInward` |
| Swing only in the app and ui packages | `swingStaysInTheUserInterface` |

For a Spring backend organized by feature modules, Spring Modulith's `ApplicationModules.verify()` can replace the layer rule.

## Other files

| Rule | Check |
| --- | --- |
| Liquibase file names, id prefixes, human email authors, rollback | `ChangelogConventionsTest` in the backend |
| Commit subject format, no Conventional Commit types | `.githooks/commit-msg`; `tools/check-repository.sh --ci <base>` in CI, which also rejects `fixup!` commits |
| No Python, no tracked plan files, LF line endings, executable scripts | `tools/check-repository.sh` |
| Function declarations, block order, `<script setup>`, macro order, no bare template strings, REST only through the generated client, described lint suppressions | `eslint.house.ts`, which ignores `src/api/generated/` |
| Analyser upgrades arrive as one change | `code-analysis` group in `.github/dependabot.yml` |
| No circular or unresolvable frontend imports | dependency-cruiser (`npm run lint:deps`) |

## Compatibility, added once there is a contract or a release

| Rule | Check |
| --- | --- |
| No unrequested breaking change to the REST contract | `oasdiff breaking --fail-on ERR <base spec> <new spec>` in CI, with the base spec built from the merge base |
| No binary-incompatible library change outside a major version | japicmp (`me.champeau.gradle.japicmp`) against the last released artifact, in `check` |
| No lock-heavy migration on live data | Squawk over `liquibase update-sql` output, where piloted |

## Still prose

Given/When/Then markers, naming quality, Javadoc content, the smallest change, UI copy tone, design decisions and reports need judgment and stay in the skills.
