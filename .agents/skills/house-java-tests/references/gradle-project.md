# Gradle wiring for test fixtures

## Owning module

Apply the fixture plugin next to the module's convention plugins:

```groovy
plugins {
    id '<project>.java-conventions'
    id 'java-test-fixtures'
}

dependencies {
    testFixturesApi libs.assertj.core
    testFixturesImplementation libs.commons.csv
    testImplementation platform(libs.junit.bom)
    testImplementation libs.junit.jupiter
}
```

- Use `testFixturesApi` for libraries that fixture signatures expose to consumers, such as AssertJ types in `Condition<T>` factories or JUnit converter interfaces.
- Use `testFixturesImplementation` for libraries used only inside fixture bodies.
- The production artifact keeps only production dependencies; fixtures publish as a separate variant.

## Consuming module

```groovy
dependencies {
    testImplementation testFixtures(project(':libs:pricing'))
}
```

- Consume another module's fixtures explicitly; do not copy fixture classes between modules.
- Do not make production source sets depend on fixtures.

## Shared test utilities

- Put domain-independent helpers shared by several modules in `:support:test-utils` as a normal library consumed with `testImplementation project(':support:test-utils')`.
- Keep domain fixtures in the owning module's fixture variant instead of the shared module.

## Version catalog

- Import JUnit through its BOM and declare AssertJ, Mockito and Testcontainers in the catalog, grouping libraries used together in a test bundle when Gradle is used.
