# Object factories, canonical instances and test builders

Fixtures keep the Given phase short: a valid default, focused customization, and no irrelevant data.

## Choose the lightest mechanism

| Situation | Mechanism |
| --- | --- |
| Tiny type, obvious construction, little reuse | Construct directly in the test |
| Small type, usually one valid shape | Canonical instance factory |
| A few recurring scenario differences | Named variant methods |
| Wide or optional-rich type, tests vary one or two fields | Test builder |

## Canonical instances and variants

- Make defaults valid under production invariants, realistic and deterministic: fixed UUIDs and instants, and no `Instant.now()`, random values, or locale and time-zone dependencies.
- Name factories by purpose (`validCustomer()`, `standardOrder()`, `activeSubscription()`), never `sample()`, `create()`, `dummy()` or `object1()`.
- Add a variant only for a repeated scenario, named by its meaning (`cancelledOrder()`, `orderWithStatus(status)`), with a short parameter list; switch to a builder when variants multiply.
- Derive a variant from the canonical instance through the type's `with...` methods, or reconstruct it explicitly.
- Return a fresh instance of a mutable type; share an instance only when it is immutable.
- Keep shared constants (`CUSTOMER_ID_ALICE`, `T0`) only for values that are reused and carry meaning.

```java
@UtilityClass
public class OrderFixtures {
    public final UUID ORDER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    public Order validOrder() {
        return new Order(ORDER_ID, OrderStatus.NEW, List.of(new OrderLine("P-100", 2)), "customer-123");
    }

    public Order orderWithStatus(OrderStatus status) {
        final Order base = validOrder();
        return new Order(base.id(), status, base.lines(), base.customerRef());
    }
}
```

## Builders

- Start from a valid canonical state, expose fluent methods only for meaningful fields in domain terms, and end with `build()`.
- Return builders from the `<Type>Fixtures` class with one entry-point style per project (`aCustomer()`, `anOrder()`).
- Add nested builders or sub-fixtures only when the object graph needs them, and keep domain-significant differences visible in the test.

```java
public class CustomerBuilder {
    private String email = "alice@example.test";
    private boolean active = true;

    public CustomerBuilder email(String email) {
        this.email = email;
        return this;
    }

    public CustomerBuilder active(boolean active) {
        this.active = active;
        return this;
    }

    public Customer build() {
        return new Customer(CUSTOMER_ID_ALICE, "Alice Example", email, active);
    }
}
```

```java
// Given
final Customer customer = aCustomer()
        .email("billing@example.test")
        .active(false)
        .build();
```

## Documentation and tests

- Document what "valid" means, the chosen defaults, whether results are fresh or shared, and the meaning of each variant.
- Test non-trivial fixtures: canonical validity, variants, builder defaults and customization, and the absence of shared state.

## Avoid

- Long positional parameter lists, builders that mirror every field, invalid defaults presented as normal, one variant per field, and factories that hide aggregate structure.
- Parsing CSV in builders; decode table input with converters or aggregators instead.
