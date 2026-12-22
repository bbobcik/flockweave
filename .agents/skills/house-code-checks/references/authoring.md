# Authoring checks

Read this before adding or changing a check, or before adding checks to an existing repository.

## Choose the mechanism

Use the first level that can express the rule:

1. Code structure: a type, factory, sealed hierarchy or module dependency that makes the wrong code impossible to write.
2. Error Prone and NullAway, for API misuse and nullness.
3. Checkstyle, for source syntax: `final`, `var`, braces, imports, banned imports, Javadoc presence.
4. ArchUnit, for structure in bytecode: package and layer dependencies, naming, annotations, forbidden calls.
5. A JUnit test or Gradle task, for files that are not code: changelogs, catalogs, configuration.
6. ESLint and dependency-cruiser for frontends; a repository script in CI for commit subjects, tracked files and line endings.
7. Prose in a skill or `AGENTS.md`, only for what needs judgment.

The [rule catalog](rule-catalog.md) lists the house rules already mapped to checks; copy their configuration instead of writing it again.

## Write the rule

- Make it fail the build at error severity inside `./gradlew check` or `npm run lint`; agents ignore warnings.
- Make the message name the fix: what to write instead, and the helper or module to use (Checkstyle `<message>`, ArchUnit `.because(...)`, the ESLint rule's `message`).
- Keep one configuration per repository: the `<prefix>.code-quality` convention plugin, `config/checkstyle/`, one `ArchitectureTest` per module, and the frontend's ESLint configuration.
- Write ArchUnit rules as `@ArchTest static final ArchRule` fields named for the property they keep (`timeComesFromAnInjectedClock`); use `allowEmptyShould(true)` only for rules that may have nothing to check yet, and move rules shared by several modules into test fixtures or `support:test-utils`.
- Test custom rule code (an `ArchCondition`, an XPath query, a file parser) against one compliant and one violating sample.
- Keep the configuration cache reusable: configure checks through the convention plugin and providers, never by reading files or running processes at configuration time.
- Once a check enforces a rule, delete the rule from the project's `AGENTS.md`; keep it in the `house-*` skills, which also serve repositories without the check.

## Add checks to an existing repository

- Before introducing a mandatory check, establish project approval and assess existing violations per rule without changing enforcement. Reuse approval already granted for that change.
- Block only new violations at first: ArchUnit `FreezingArchRule`, Error Prone and NullAway as warnings with an agreed date or count for errors, a Checkstyle suppressions file that lists existing files.
- Shrink a baseline in separate changes; never add entries to it.
