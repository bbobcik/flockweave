package cz.auderis.flockweave.organization;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.Version;

import java.util.UUID;

@Entity
@Table(name = "fw_project")
class Project {
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;
    @Column(nullable = false, length = 200)
    private String name;
    @Version
    private long version;

    protected Project() { }
    Project(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    UUID id() {
        return id;
    }

    String name() {
        return name;
    }
}
