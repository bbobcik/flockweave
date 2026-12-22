package cz.auderis.flockweave.organization;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.test.context.support.WithMockUser;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:project-access;DB_CLOSE_DELAY=-1")
@Transactional
@WithMockUser(username = "operator", roles = "ADMIN")
class ProjectAccessTest {
    @Autowired
    private ProjectService projects;

    @Test
    void shouldScopeLookupsAndObserveMembershipRemoval() {
        final ResearcherSummary alice = projects.createResearcher("Alice");
        final ResearcherSummary bob = projects.createResearcher("Bob");
        final ProjectSummary red = projects.createProject("Red");
        final ProjectSummary blue = projects.createProject("Blue");
        projects.addMember(red.id(), alice.id());
        projects.addMember(blue.id(), bob.id());
        assertThat(projects.visibleProjects(alice.id())).extracting(ProjectSummary::id).containsExactly(red.id());
        assertThat(projects.findMembership(blue.id(), alice.id())).isEmpty();
        assertThat(projects.findMembership(java.util.UUID.randomUUID(), alice.id())).isEmpty();
        projects.removeMember(red.id(), alice.id());
        assertThat(projects.findMembership(red.id(), alice.id())).isEmpty();
    }
}
