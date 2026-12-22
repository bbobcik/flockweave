---
name: house-spring-data-jpa
description: "Design and review Spring Data repositories, Hibernate entity mappings, JPQL, projections, fetch plans and transactional updates. Use before adding native SQL or JDBC to a Spring feature."
---

# Spring Data JPA and Hibernate

Use Hibernate as the persistence provider and Spring Data JPA interfaces for ordinary relational reads and writes in Spring applications.
Apply the established module contract and supported versions.
Do not infer a preference for raw SQL from nearby JDBC helpers, native annotations or an older SQL-heavy module.
A Spring Data interface filled with native queries still bypasses the intended mapping model.

- For a new feature start from the [catalog example](references/catalog-example.md) with two entities, projection, specification, transaction and test.
- For existing base repositories, composite keys, converters, advanced fetch plans, locking, cache or specialized reads consult [advanced patterns](references/advanced.md).
- For a Liquibase migration choose structured XML changes. See the schema skill when included.

## Before coding

1. Trace the use case, access scope, transaction owner and required output. Identify the aggregate changed by a command, or the exact read model a query must return.
2. Inspect the changelog, module repository base, scanning configuration, mappings, converters and tests. Reuse an existing model before inventing a second representation.
3. Identify row identity, business uniqueness, association ownership, optional fields, version policy, cardinality, ordering and expected result size.
4. Choose the simplest operation that expresses those semantics in the mapping model. Do not create a table-shaped CRUD service for every association.

## Query selection

| Need | First choice | Check |
| --- | --- | --- |
| Lookup, existence or count | Derived `findBy…`, `existsBy…`, `countBy…` | Include owner or tenant in the predicate. Back an optional single result with uniqueness. |
| Fixed joins, expressions, grouping or aggregates | Explicit JPQL in `@Query` with named parameters | Navigate mapped attributes. Match aliases to projection accessors and handle empty aggregates. |
| Read-only list or report | Closed interface projection or JPQL constructor projection | Select only required data. Map internal projections to application responses. |
| Detail with known relationships | A dedicated entity graph or a bounded fetch join | Verify optional rows survive, avoid N+1 and accidental multiplication. |
| Composable search | Spring Data specifications over the Criteria API | Combine mandatory access scope with optional filters. Keep loading and count concerns separate. |
| Provider-specific capability | Supported Hibernate HQL, mapping type or a typed repository fragment | Verify against the installed provider and dialect. |
| Genuine database operation outside that model | Isolated native query, bulk loader or JDBC adapter | Explain the missing capability and verify equivalent behavior on the target engine. |

A long derived name is a reason to consider JPQL.
A missing mapping is a reason to inspect the domain model.
Neither justifies immediately writing SQL.

## Entity and repository contracts

- Keep entities as proxy-compatible classes with a protected no-argument constructor, consistent access strategy, explicit mappings and intent-revealing mutation methods. Use records for projections and values where supported.
- Reuse the project's established repository base. Prefer a narrow package-local interface for a focused read model. Use `JpaRepository` when its broader operations belong in the adapter. Keep unrelated writes inaccessible to callers.
- Match the actual identifier type throughout. Distinguish an internal sequence id from an immutable external identifier. Keep associations, mutable fields and generated null ids out of reflexive equality and string generation.
- Map constraints in the schema. Align lengths, precision, nullability, storage codes, sequence allocation and version types. Avoid ordinal enums, automatic schema updates and broad cascades to shared data.
- Prefer lazy associations and explicit per-use-case loading. Set both sides of bidirectional changes and update the owning side. Use orphan removal only for exclusively owned children.
- Put transaction boundaries on application operations. Resolve authorization before mutation. Load the managed row and apply a domain change. Let dirty checking synchronize it. Never bind an incoming DTO directly to a detached entity graph for merge.
- Use `@Version` for mutable concurrent records. Validate the caller's expected version when editing an earlier snapshot. Test a real competing commit separately.
- Read-only transactions support mapping while the persistence context is open. Do not depend on lazy traversal during JSON serialization or treat a hint as access control.

## Review and verification

For every new `nativeQuery`, `@NativeQuery`, `createNativeQuery`, JDBC call or SQL fragment, identify the specific database feature or measured limitation.
For example, PostgreSQL full-text ranking with an existing specialized index may warrant a native read. A scoped fingerprint lookup normally needs a mapped attribute and projection.
Keep exceptional SQL behind a typed contract, bind values, allowlist dynamic identifiers and prevent SQL fragments spreading into services.
Do not rewrite historical migrations or unrelated working queries during an ordinary feature change.

Apply the real changelog to an isolated database, validate Hibernate mappings and execute each custom query.
Flush and clear before read-back. Verify tenant isolation, duplicate and absent rows, nulls, ordering ties, page boundaries, lazy access, transaction rollback and relevant statement counts.
Use the actual database for dialect-specific behavior, locking, indexes and plans.
Test both successful and conflicting writes. A mocked repository cannot establish query correctness.
