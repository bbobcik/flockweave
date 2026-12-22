# Fakes, stubs and other test doubles

Doubles keep tests focused on domain behavior instead of wiring ceremony; over-mocking shifts tests toward incidental call choreography.

Contents: choosing a double, fakes, recording fakes, stubs, Mockito, rules for every double.

## Choose the least powerful double

| Double | Use when |
| --- | --- |
| Dummy | The collaborator is irrelevant; the test needs a non-null placeholder |
| Stub | The test needs one or two canned answers and no model or recording |
| Fake | The collaborator has behavior that is easier to model than to mock, several tests need it, or in-memory state makes tests clearer (repositories, gateways, publishers, lookups) |
| Recording fake | Order, count or payload of outputs is the behavior |
| Mockito mock | The interaction itself is the behavior, the dependency has little domain behavior, and the module already uses Mockito |
| Spy | Real or fake behavior is useful and one interaction must also be verified |

Use these terms precisely in names and documentation; not every double is a mock.
Prefer state-based assertions; verify interactions only when the effect is the interaction.

## Fakes

- Model only the behavior the tests need, as a small in-memory state with fluent setup methods and read-only inspection views.
- Throw a clear exception for unconfigured or unsupported calls instead of returning `null` or a silent default.
- Keep the fake single-threaded unless the code under test calls it concurrently, and then document its guarantees.
- Create a fresh instance per test; avoid `reset()` methods and shared mutable fakes.

```java
public class FakeExchangeRateService implements ExchangeRateService {
    private final Map<String, BigDecimal> rates = new LinkedHashMap<>();
    private final List<String> requestedPairs = new ArrayList<>();

    public FakeExchangeRateService withRate(String pair, BigDecimal rate) {
        rates.put(pair, rate);
        return this;
    }

    public List<String> requestedPairs() {
        return List.copyOf(requestedPairs);
    }

    @Override
    public BigDecimal rateFor(String pair) {
        requestedPairs.add(pair);
        final BigDecimal rate = rates.get(pair);
        if (null == rate) {
            throw new IllegalStateException("No fake exchange rate configured for pair %s".formatted(pair));
        }
        return rate;
    }
}
```

## Recording fakes

- Record outputs in a list and expose an immutable copy, so tests assert on data instead of counting calls.

```java
// Then
assertThat(sender.sentMessages())
        .extracting(NotificationMessage::subject)
        .containsExactly("Simulation started", "Simulation finished");
```

## Stubs

- Keep a stub to a map of canned answers with an explicit default, such as `values.getOrDefault(key, false)` for a feature flag.

## Mockito

- Use Mockito to verify that a call happened with particular arguments or did not happen, or to stub one or two answers in a single test.
- Switch to a fake when setup becomes a chain of `when(...).thenReturn(...)`, when the collaborator has domain behavior, or when several tests need the same model.

```java
// Then
verify(publisher).publish(argThat(message -> message.topic().equals("simulation.done")));
verifyNoMoreInteractions(publisher);
```

## Rules for every double

- Name doubles `Fake<Service>`, `Stub<Service>`, `Recording<Service>`, `Dummy<Service>` or `InMemory<Repository>`.
- Keep a double used by one test class private to it; put shared doubles in `src/testFixtures/java`, not in generic `...Fixtures` utility classes.
- Avoid ambient time, random identifiers, network, filesystem, default locale or time zone, and uncontrolled threads; inject a clock and fixed values.
- Document the replaced abstraction, what is modeled and omitted, the defaults, and which methods are for setup and which for inspection.
- Test reusable fakes: configured behavior, missing setup, recorded output, repeated calls and unsupported operations.
