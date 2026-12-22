# Catalog persistence blueprint

Contents — [Identity](#identity), [Queries](#queries), [Commands](#commands), [Round trip](#round-trip).

Use this vertical slice as a model for a feature, adapting the package, identifier types, authorization and business constraints.
The matching Liquibase example is `002-catalog.xml` in the schema skill.
The two tables are `catalog_owner(code)` and `catalog_item(id, owner_code, code, label, sys_version)`.
Use the owning feature's package boundaries. Here all files share one package with the application for a minimal executable example.
The repository stays package-private. No controller sees an entity.

## Identity

An owner has a stable assigned key.
Each item has an internal sequence key and a distinct business key unique within its owner.
The owner is shared. Deleting an item must never delete its owner.
The database enforces uniqueness even when concurrent writers race.

### CatalogOwner.java

```java
package org.example.sample;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "catalog_owner")
class CatalogOwner {

    @Id
    @Column(name = "code", length = 32, nullable = false, updatable = false)
    private String code;

    /** Used by Hibernate when materializing an owner. */
    protected CatalogOwner() {
    }

    CatalogOwner(String code) {
        this.code = code;
    }

    String code() {
        return code;
    }
}
```

### CatalogItem.java

```java
package org.example.sample;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.NaturalId;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "catalog_item")
class CatalogItem {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "itemIds")
    @SequenceGenerator(name = "itemIds", sequenceName = "seq_catalog_item", allocationSize = 1)
    private @Nullable Long id;

    @NaturalId
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_code", nullable = false, updatable = false)
    private CatalogOwner owner;

    @NaturalId
    @Column(name = "code", length = 32, nullable = false, updatable = false)
    private String code;

    @Column(name = "label", length = 120, nullable = false)
    private String label;

    @Version
    @Column(name = "sys_version", nullable = false)
    private long version;

    /** Used by Hibernate when hydrating the row. */
    protected CatalogItem() {
    }

    CatalogItem(CatalogOwner owner, String code, String label) {
        this.owner = owner;
        this.code = code;
        this.label = label;
    }

    void rename(String newLabel) {
        if (newLabel.isBlank() || newLabel.length() > 120) {
            throw new IllegalArgumentException("Expected a nonblank label of at most 120 characters");
        }
        label = newLabel;
    }

    String ownerCode() {
        return owner.code();
    }

    String code() {
        return code;
    }

    String label() {
        return label;
    }

    long version() {
        return version;
    }
}
```

## Queries

Expose only the operations this feature needs.
The derived detail query uses an explicit traversal boundary in `Owner_Code`.
The list projects scalar values and never initializes a collection.
Use the final id as a tie breaker and an unsorted page request so callers cannot silently redefine the order.
The projection is internal. Map to the application's response type before crossing its boundary.

### ItemSummary.java

```java
package org.example.sample;

interface ItemSummary {
    String getCode();

    String getLabel();
}
```

### CatalogItemRepository.java

```java
package org.example.sample;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

interface CatalogItemRepository extends Repository<CatalogItem, Long>, JpaSpecificationExecutor<CatalogItem> {

    <S extends CatalogItem> S save(S item);

    Optional<CatalogItem> findByOwner_CodeAndCode(String ownerCode, String code);

    @EntityGraph(attributePaths = "owner")
    Optional<CatalogItem> findDetailByOwner_CodeAndCode(String ownerCode, String code);

    @Query(/* language=JPAQL */ """
            select item.code as code, item.label as label
              from CatalogItem item
             where item.owner.code = :owner
             order by item.label, item.id
            """)
    Slice<ItemSummary> listSummaries(@Param("owner") String owner, Pageable page);
}
```

Use the detail method only for use cases consuming the associated owner.
The specification executor adds broad operations including mutations.
Omit it unless dynamic filtering is needed and keep it behind an adapter that always applies the authorized scope.

### ItemFilters.java

```java
package org.example.sample;

import org.springframework.data.jpa.domain.Specification;

final class ItemFilters {

    private ItemFilters() {
    }

    static Specification<CatalogItem> visibleTo(String ownerCode) {
        return (root, query, builder) -> builder.equal(root.get("owner").get("code"), ownerCode);
    }

    static Specification<CatalogItem> labeled(String label) {
        return (root, query, builder) -> builder.equal(root.get("label"), label);
    }
}
```

## Commands

The application resolves and authorizes the owner before this internal call.
Compare the caller's expected version to catch stale input.
Hibernate's version predicate catches a second writer racing after the read.
Translate both conflicts at the application boundary, including failures at commit.
No detached request entity, manual version increment or second save is necessary.

### CatalogCommands.java

```java
package org.example.sample;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ConcurrentModificationException;

@Service
class CatalogCommands {

    private final CatalogItemRepository items;

    CatalogCommands(CatalogItemRepository items) {
        this.items = items;
    }

    @Transactional
    void rename(String authorizedOwner, String code, long expectedVersion, String label) {
        final CatalogItem item = items.findByOwner_CodeAndCode(authorizedOwner, code)
                .orElseThrow();
        if (item.version() != expectedVersion) {
            throw new ConcurrentModificationException("Catalog item changed since it was read");
        }
        item.rename(label);
    }
}
```

The example uses a class proxy for a package-visible transactional method.
For interface proxies expose a public service contract.
Replace the example exceptions with the project's missing-item and conflict types.

## Round trip

Use an isolated database with the XML migration applied and schema validation enabled.
Run through the Spring proxy. Flush and clear before observing stored state.
Test separate commit boundaries and competing transactions on the target engine in addition to this smoke test.

### CatalogPersistenceTest.java

```java
package org.example.sample;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.transaction.annotation.Transactional;

import java.util.ConcurrentModificationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@Transactional
class CatalogPersistenceTest {

    @Test
    void shouldIsolateOwnersAndRejectStaleEdits(@Autowired EntityManager manager,
            @Autowired CatalogItemRepository items, @Autowired CatalogCommands commands) {
        // Given
        final var first = new CatalogOwner("north");
        final var second = new CatalogOwner("south");
        manager.persist(first);
        manager.persist(second);
        final var a = new CatalogItem(first, "X", "Old");
        final var b = new CatalogItem(second, "X", "New");
        items.save(a);
        items.save(b);
        manager.flush();
        final long version = a.version();
        manager.clear();

        // When
        commands.rename("north", "X", version, "New");
        manager.flush();
        manager.clear();
        final PageRequest page = PageRequest.of(0, 10);
        final Slice<ItemSummary> rows = items.listSummaries("north", page);
        final Specification<CatalogItem> filter = ItemFilters.visibleTo("north")
                .and(ItemFilters.labeled("New"));
        final CatalogItem detail = items.findDetailByOwner_CodeAndCode("north", "X").orElseThrow();

        // Then
        assertThat(rows.getContent()).extracting(ItemSummary::getLabel).containsExactly("New");
        assertThat(items.count(filter)).isEqualTo(1);
        manager.clear();
        assertThat(detail.ownerCode()).isEqualTo("north");
        assertThat(detail.code()).isEqualTo("X");
        assertThat(detail.label()).isEqualTo("New");
        assertThat(detail.version()).isGreaterThan(version);
        assertThatExceptionOfType(ConcurrentModificationException.class)
                .isThrownBy(() -> commands.rename("north", "X", version, "Stale"));
    }
}
```
