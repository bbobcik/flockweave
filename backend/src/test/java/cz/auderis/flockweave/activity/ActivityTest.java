package cz.auderis.flockweave.activity;

import cz.auderis.flockweave.identity.enrollment.EnrollmentService.Access;
import cz.auderis.flockweave.organization.ProjectService;
import cz.auderis.flockweave.organization.ProjectSummary;
import cz.auderis.flockweave.organization.ResearcherSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:activity-test;DB_CLOSE_DELAY=-1")
@Transactional
@WithMockUser(username = "operator", roles = "ADMIN")
class ActivityTest {
    @Autowired private ProjectService projects;
    @Autowired private PresenceService presence;
    @Autowired private PresenceRepository repository;
    @Autowired private ActivityController activity;

    @Test
    void shouldShowOnlyCurrentMembersAndKeepHookDeclaration() {
        final ProjectSummary project = projects.createProject("Red");
        final ResearcherSummary alice = projects.createResearcher("Alice");
        final ResearcherSummary bob = projects.createResearcher("Bob");
        projects.addMember(project.id(), alice.id());
        final UUID session = UUID.randomUUID();
        final Access access = new Access(session, project.id(), alice.id(), project.name());
        presence.checkIn(access, true);
        presence.seen(access);
        assertThat(repository.findById(session).orElseThrow().hooks).isTrue();
        assertThat(activity.projectActivity(project.id()).participants())
                .extracting(ActivityController.Participant::researcherId).containsExactly(alice.id());
        projects.removeMember(project.id(), alice.id());
        assertThat(activity.projectActivity(project.id()).participants()).isEmpty();
        assertThat(bob.id()).isNotEqualTo(alice.id());
    }
}
