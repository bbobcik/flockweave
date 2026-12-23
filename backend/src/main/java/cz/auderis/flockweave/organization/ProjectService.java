package cz.auderis.flockweave.organization;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Owns project administration and current membership lookups. */
@Service
@Transactional
@PreAuthorize("hasRole('ADMIN')")
public class ProjectService {
    /** A membership has ended, including grants derived from it. */
    public record MemberRemoved(UUID projectId, UUID researcherId) {}

    private final ApplicationEventPublisher events;
    private final ProjectRepository projects;
    private final ResearcherRepository researchers;
    private final MembershipRepository memberships;

    ProjectService(ProjectRepository projects, ResearcherRepository researchers, MembershipRepository memberships,
            ApplicationEventPublisher events) {
        this.events = events;
        this.projects = projects;
        this.researchers = researchers;
        this.memberships = memberships;
    }

    /** Creates a project with an immutable external identifier. */
    public ProjectSummary createProject(String name) {
        final Project project = projects.save(new Project(UUID.randomUUID(), validName(name)));
        return summary(project);
    }

    /** Creates a researcher with an immutable external identifier. */
    public ResearcherSummary createResearcher(String name) {
        final Researcher researcher = researchers.save(new Researcher(UUID.randomUUID(), validName(name)));
        return new ResearcherSummary(researcher.id(), researcher.name());
    }

    /** Lists researchers for the operator. */
    @Transactional(readOnly = true)
    public List<ResearcherSummary> listResearchers() {
        return researchers.findAll().stream().map(r -> new ResearcherSummary(r.id(), r.name())).toList();
    }

    /** Lists projects for the operator. */
    @Transactional(readOnly = true)
    public List<ProjectSummary> listProjects() {
        return projects.findAll().stream().map(this::summary).toList();
    }

    /** Adds a researcher to a project, or leaves an existing membership unchanged. */
    public void addMember(UUID projectId, UUID researcherId) {
        final Project project = projects.findById(projectId)
                .orElseThrow(() -> new IllegalArgumentException("Project not found"));
        final Researcher researcher = researchers.findById(researcherId)
                .orElseThrow(() -> new IllegalArgumentException("Researcher not found"));
        if (memberships.findByProjectIdAndResearcherId(projectId, researcherId).isEmpty()) {
            memberships.save(new Membership(project, researcher));
        }
    }

    /** Removes a membership if it exists. */
    public void removeMember(UUID projectId, UUID researcherId) {
        memberships.deleteByProjectIdAndResearcherId(projectId, researcherId);
        events.publishEvent(new MemberRemoved(projectId, researcherId));
    }

    /** Returns only projects currently accessible to the researcher. */
    @Transactional(readOnly = true)
    public List<ProjectSummary> visibleProjects(UUID researcherId) {
        return memberships.findByResearcherId(researcherId).stream()
                .map(Membership::project)
                .map(this::summary)
                .toList();
    }

    /** Returns the project only if the researcher is currently a member. */
    @PreAuthorize("permitAll()")
    @Transactional(readOnly = true)
    public Optional<ProjectSummary> findMembership(UUID projectId, UUID researcherId) {
        return memberships.findByProjectIdAndResearcherId(projectId, researcherId)
                .map(Membership::project)
                .map(this::summary);
    }

    /** Serializes project-scoped operations within the caller's transaction. */
    @PreAuthorize("permitAll()")
    public void lockProject(UUID projectId) {
        if (projects.lockById(projectId).isEmpty()) {
            throw new IllegalArgumentException("Project unavailable");
        }
    }

    /** Lists the directory of a project for a current member. */
    @PreAuthorize("permitAll()")
    @Transactional(readOnly = true)
    public List<ResearcherSummary> directory(UUID projectId, UUID memberId) {
        if (memberships.findByProjectIdAndResearcherId(projectId, memberId).isEmpty()) {
            throw new IllegalArgumentException("Project unavailable");
        }
        return memberships.findByProjectId(projectId).stream()
                .map(Membership::researcher)
                .map(researcher -> new ResearcherSummary(researcher.id(), researcher.name()))
                .toList();
    }

    private ProjectSummary summary(Project project) {
        final List<UUID> ids = memberships.findByProjectId(project.id()).stream()
                .map(Membership::researcher)
                .map(Researcher::id)
                .toList();
        return new ProjectSummary(project.id(), project.name(), ids);
    }

    private String validName(String name) {
        if (name == null || name.isBlank() || name.length() > 200) {
            throw new IllegalArgumentException("Name must contain 1 to 200 characters");
        }
        return name.strip();
    }
}
