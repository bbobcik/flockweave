# House Java examples

Contents: locals, braces and named values; records; named factories; embedded languages; nullness and Optional; time.

## Locals, braces and named intermediate values

Drifted:

```java
var topic = prefix + "/" + terminal.getMacAddress();
if (message == null) return;
client.publish(topic, new MqttMessage(jsonMapper.writeValueAsBytes(event.messagePayload())));
```

House style:

```java
final String macAddress = terminal.getMacAddress();
final String topic = "%s/%s".formatted(prefix, macAddress);
if (null == message) {
    return;
}
final byte[] payload = jsonMapper.writeValueAsBytes(event.messagePayload());
final var mqttMessage = new MqttMessage(payload);
client.publish(topic, mqttMessage);
```

Deferred single assignment stays `final`:

```java
final byte[] messageData;
if (null == payload) {
    messageData = EMPTY_MESSAGE;
} else if (payload instanceof String text) {
    messageData = text.getBytes(StandardCharsets.UTF_8);
} else {
    messageData = jsonMapper.writeValueAsBytes(payload);
}
```

Either `null == x` or `x == null` is acceptable; keep the style of the file you edit.

## Records

```java
/**
 * Describes one delivery interval with its provider revision.
 *
 * <p>The interval is half-open: {@code from} is inclusive and {@code to} is exclusive.
 * Instances are immutable and safe to share between threads.
 *
 * @param from  inclusive start of the observation
 * @param to    exclusive end of the observation
 * @param value normalized value in megawatts
 */
public record DeliveryReading(
        /** Inclusive start of the observation. */
        Instant from,

        /** Exclusive end of the observation. */
        Instant to,

        /** Normalized value in megawatts; compared without regard to scale. */
        BigDecimal value
) {
    /**
     * Rejects empty or inverted intervals.
     */
    public DeliveryReading {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        if (!from.isBefore(to)) {
            throw new IllegalArgumentException("Reading interval must not be empty: %s..%s".formatted(from, to));
        }
    }

    /**
     * Compares normalized values independently of their decimal scale.
     */
    public boolean sameValue(DeliveryReading other) {
        return value.compareTo(other.value()) == 0;
    }
}
```

## Named factories for variants

```java
public static ImportBatch forInvoices(ImportRequest request, List<Invoice> invoices) {
    return new ImportBatch(request, List.of(), invoices, List.of());
}
```

Callers write `ImportBatch.forInvoices(request, invoices)` instead of passing several empty lists.

## Embedded languages

In Spring persistence use mapped JPQL first. Use SQL text blocks only for justified database-specific operations and keep parameters and result mapping together.
Write a non-trivial regular expression as a `Pattern.COMMENTS` text block with named groups and a comment per part, and test accepted and rejected inputs.

```java
@Query(/* language=JPAQL */ """
        select dataset.version
          from Dataset dataset
         where dataset.id = :id
           and dataset.retiredAt is null
        """)
Optional<Long> findActiveVersion(@Param("id") Long id);
```

```java
private static final Pattern DURATION = Pattern.compile(/* language=RegExp */ """
        (?<amount> [0-9]+ )          # required whole number
        (?: \\. (?<fraction> [0-9]+ ) )?  # optional fraction
        \\s* (?<unit> h | min | s )  # unit
        """, Pattern.COMMENTS);
```

## Nullness and Optional

```java
public Optional<Member> findMember(MemberId memberId) {
    Objects.requireNonNull(memberId, "memberId");
    final Member member = membersById.get(memberId);
    return Optional.ofNullable(member);
}
```

## Time

```java
@RequiredArgsConstructor
class InvitationService {
    private final Clock clock;

    Invitation issue(Subject subject) {
        final Instant issuedAt = clock.instant();
        final Instant expiresAt = issuedAt.plus(INVITATION_VALIDITY);
        return new Invitation(subject, issuedAt, expiresAt);
    }
}
```
