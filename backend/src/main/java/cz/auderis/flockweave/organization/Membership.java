package cz.auderis.flockweave.organization;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.Column;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;

import java.util.UUID;

@Entity
@Table(name = "fw_membership", uniqueConstraints = @UniqueConstraint(columnNames = {"project_id", "researcher_id"}))
class Membership {
    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "researcher_id", nullable = false)
    private Researcher researcher;

    protected Membership() { }
    Membership(Project project, Researcher researcher) {
        this.id = UUID.randomUUID();
        this.project = project;
        this.researcher = researcher;
    }

    Project project() {
        return project;
    }

    Researcher researcher() {
        return researcher;
    }
}
