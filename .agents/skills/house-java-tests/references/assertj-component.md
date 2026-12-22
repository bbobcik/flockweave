# Reusable AssertJ components

Assertion support keeps tests dense in meaning and produces diagnostic failures; it fills gaps in AssertJ rather than wrapping it.

Contents: choosing a mechanism, conditions, typed accessors, custom assertions, representation, documentation and tests.

## Choose the lightest mechanism

| Need | Mechanism |
| --- | --- |
| Local check that reads clearly | Built-in AssertJ: `extracting`, `returns`, `satisfies`, `usingRecursiveComparison()`, comparators, iterable filters |
| Named boolean predicate reused across tests or in `are(...)` and filters | `Condition<T>` factory |
| A field that already has a strong AssertJ type | Typed assertion accessor |
| Several coordinated domain checks repeated across tests | Custom `AbstractAssert` subclass |
| Failure output consistently noisy for a type | Custom representation |

## Naming

- Put `Condition<T>` factories and typed accessors in `<Type>Assertions`, never in a `...Fixtures` class.
- Name a condition factory after the predicate so it reads inside `is(...)` or `has(...)`: `httpMethod("POST")`, `endpointUri("https://...")`, `sampleCount(3)`.
- End accessor names with `Assert` (`endpointUriAssert(actual)`) to show that they return an assertion.
- Name a custom assertion class `<Type>Assert` with an entry point such as `assertThatDescriptor(actual)`.

## Conditions

- Keep each condition to one concept, without side effects or hidden logic.
- Write a description that reads naturally and includes significant parameter values.
- Make null behavior explicit; prefer null-safe predicates unless null must fail loudly.
- Accept string arguments for typed values (dates, decimals, URIs) to keep tests compact.

```java
public Condition<HttpServiceInvocationDescriptor> endpointUri(String expectedUriSpec) {
    final URI expectedUri = URI.create(expectedUriSpec);
    final Predicate<HttpServiceInvocationDescriptor> predicate =
            descriptor -> null != descriptor && Objects.equals(descriptor.endpointUri(), expectedUri);
    return new Condition<>(predicate, "endpoint URI %s", expectedUri);
}
```

## Typed accessors

- Return the most specific built-in assertion type, add `describedAs` when it improves failures, and add accessors only for fields that tests use.

```java
public AbstractUriAssert<?> endpointUriAssert(HttpServiceInvocationDescriptor actual) {
    return assertThat(actual.endpointUri()).describedAs("endpoint URI");
}
```

## Custom assertions

- Write an `AbstractAssert` subclass only when conditions and accessors no longer give enough structure; never one that forwards getter by getter.
- Call `isNotNull()` in each check, report expected and actual values with `failWithMessage`, and return `this`.
- Offer compact combined checks where tests repeat a pair, such as `hasIdAndName(id, name)`.
- Where the project uses soft assertions, expose the assertion through a `SoftAssertions` subclass that calls `proxy(...)`.

```java
public class DescriptorAssert extends AbstractAssert<DescriptorAssert, HttpServiceInvocationDescriptor> {
    public DescriptorAssert(HttpServiceInvocationDescriptor actual) {
        super(actual, DescriptorAssert.class);
    }

    public static DescriptorAssert assertThatDescriptor(HttpServiceInvocationDescriptor actual) {
        return new DescriptorAssert(actual);
    }

    public DescriptorAssert hasHttpMethod(String expectedMethod) {
        isNotNull();
        if (!Objects.equals(actual.httpMethod(), expectedMethod)) {
            failWithMessage("Expected HTTP method <%s> but was <%s>", expectedMethod, actual.httpMethod());
        }
        return this;
    }
}
```

## Representation

- Register a formatter with `StandardRepresentation.registerFormatterForType(...)` only as a deliberate suite-level decision, in a dedicated assertion-support class, when the concise form helps many failures.
- Prefer a per-assertion representation when only a few assertions benefit, and keep every representation stable and free of omitted critical fields.

## Documentation and tests

- Document what each component asserts, its null semantics, and any special interpretation of parameters.
- Test reusable components: success, expected failure, null behavior, absent values and the quality of representative failure messages.
