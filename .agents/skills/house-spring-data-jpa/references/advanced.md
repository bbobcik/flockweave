# Advanced persistence choices

These are alternatives to adapt to a specific use case.
The catalog example is the runnable starting point.
Imports and surrounding types are omitted in the sketches below.

## Repository base and write intent

Check repository scanning and module dependencies before extending an interface.
Where the project configures Hypersistence Utils `BaseJpaRepositoryImpl` as its repository base, use its matching `BaseJpaRepository` interface and the project's supported version.
Do not install another base or duplicate repository scanning just to reproduce the pattern.

```java
interface RevisionRepository extends BaseJpaRepository<Revision, Long> {

    Optional<Revision> findByOwnerCodeAndRevision(String ownerCode, long revision);
}
```

- For a new instance call `persist` on that base. With standard Spring Data use the result of `save` for a new instance with reliable new-state detection.
- For an existing managed entity invoke its mutation method inside the transaction. No save loop is needed.
- If intentionally merging detached state, validate scope and version, and continue with the returned managed instance. Avoid merging partial request graphs.
- Assigned identifiers can look like existing rows to Spring Data. Use an appropriate nullable version, explicit persistence, or a tested `Persistable.isNew()` lifecycle with persist and load callbacks.
- Extract a shared repository interface only for recurring operations with identical semantics. Mark intermediate Spring Data interfaces `@NoRepositoryBean`. A new abstract method also needs a derived query, default body, fragment or configured base implementation.

## Mapping durable values

Use an existing mapped superclass when sequence policy, audit columns and lifecycle really coincide.
Choose a single writer per audit column, such as a database default or Hibernate timestamp generation.
Keep optimistic versioning independent of update timestamps.
Map projections of stable read-only views with Hibernate `@Immutable` only when a genuine unique and stable identifier exists.
For grouped rows without such identity return a projection, never a fabricated entity id.

For a stable database code use a converter with an explicit reverse lookup.
Reject unknown codes deliberately. Preserve nulls where permitted and enforce required values in the schema.
Do not combine a converter and `@Enumerated` for the same attribute.

```java
@Converter
class StageConverter implements AttributeConverter<Stage, String> {

    @Override
    public @Nullable String convertToDatabaseColumn(@Nullable Stage stage) {
        return stage == null ? null : stage.storageCode();
    }

    @Override
    public @Nullable Stage convertToEntityAttribute(@Nullable String code) {
        return code == null ? null : Stage.fromStorageCode(code);
    }
}
```

Apply `@Convert(converter = StageConverter.class)` to the field and verify every code through a database round trip.
Prefer a mapped Hibernate type such as `@JdbcTypeCode(SqlTypes.JSON)` on a supported stack for a genuine JSON value.
Keep fields participating in keys, joins or constraints relational.
Reuse established custom array and JSON types when required by the provider version.

For an association with its own attributes map a link entity.
Use a value-based embeddable key containing the two scalar identifiers, with equality and hash code over exactly those identifiers.
The example assumes `MembershipId` contains `Long groupId` and `Long memberId` and has a provider-compatible constructor.

```java
@EmbeddedId
private MembershipId id;

@MapsId("groupId")
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "group_id", nullable = false)
private GroupEntity group;

@MapsId("memberId")
@ManyToOne(fetch = FetchType.LAZY, optional = false)
@JoinColumn(name = "member_id", nullable = false)
private MemberEntity member;
```

Verify the XML composite primary key and both foreign keys.
Do not make the same column independently writable through two properties.

## Read plans and projections

For a fixed aggregate read, select precisely the needed relationships.
A left fetch join keeps roots with no children.
For multiple collections, prefer separate bounded loads or measured batch fetching over a Cartesian product.

```java
@Query(/* language=JPAQL */ """
        select distinct report
          from Report report
          left join fetch report.lines
         where report.owner.code = :owner
           and report.id in :ids
        """)
List<Report> fetchWithLines(@Param("owner") String owner, @Param("ids") Collection<Long> ids);
```

For a page, first select ordered root IDs with the scope and filter, then load those roots with the same scope and restore the ID order.
Return early on an empty page. Avoid paging a collection fetch join.
Choose `Slice` when only continuation matters. For `Page`, test the count against distinct visible roots and omit fetch joins in the count query.
For a stable high-volume traversal consider a keyset cursor over a non-null ordered value and a unique tie breaker.

For aggregate totals use typed JPQL with a constructor projection instead of raw arrays.
The following assumes `amount` is BigDecimal and the DTO constructor accepts String, long and BigDecimal.

```java
@Query(/* language=JPAQL */ """
        select new org.example.reports.StageTotal(line.stageCode, count(line), sum(line.amount))
          from ReportLine line
         where line.report.owner.code = :owner
         group by line.stageCode
         order by line.stageCode
        """)
List<StageTotal> totals(@Param("owner") String owner);
```

Use query caching only when the project configures it and invalidation is understood.
A Hibernate cacheable query hint and named cache region need tests for freshness after writes, including external writers and scope separation.

## Custom operations and concurrency

For a single conditional transition, include the required state, owner and version in the predicate.
JPQL bulk updates bypass entity callbacks and managed state.
Choose this path only if that behavior is deliberate.
Run it inside a short transaction with no unrelated managed work. Flush before clearing and interpret zero affected rows without leaking another owner's data.

```java
@Modifying(flushAutomatically = true, clearAutomatically = true)
@Query(/* language=JPAQL */ """
        update CatalogItem item
           set item.label = :label, item.version = item.version + 1
         where item.owner.code = :owner and item.code = :code
           and item.version = :expected
        """)
int renameIfCurrent(@Param("owner") String owner, @Param("code") String code,
        @Param("expected") long expected, @Param("label") String validatedLabel);
```

For a read-modify-write invariant requiring serialization, use a dedicated entity-returning lookup with `@Lock(LockModeType.PESSIMISTIC_WRITE)` in a short transaction.
Acquire multiple rows in consistent order. Do not wait on a remote call while holding locks.
A lock on an existing row cannot replace a uniqueness constraint on a new key.

When a derived method or specification cannot express a custom operation, compose a fragment.
Extend the main interface with the fragment and put the implementation next to it using the configured postfix.
Inject the entity manager for the owning persistence unit.
This example explicitly persists a batch of new rows in a dedicated transaction owned by the caller.

```java
interface ItemInserts {
    void insertNew(List<CatalogItem> items);
}

class ItemInsertsImpl implements ItemInserts {

    private final EntityManager manager;

    ItemInsertsImpl(EntityManager manager) {
        this.manager = manager;
    }

    @Override
    public void insertNew(List<CatalogItem> items) {
        for (final CatalogItem item : items) {
            manager.persist(item);
        }
        manager.flush();
    }
}
```

Bound each input chunk. Flushing does not commit or clear the persistence context.
Choose transaction and checkpoint boundaries from the required atomicity. Verify actual batching and sequence allocation before claiming a throughput gain.
