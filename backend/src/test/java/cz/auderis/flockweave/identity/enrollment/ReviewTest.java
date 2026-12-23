package cz.auderis.flockweave.identity.enrollment;

import cz.auderis.flockweave.activity.SupervisionController;
import cz.auderis.flockweave.investigation.InvestigationService;
import cz.auderis.flockweave.organization.ProjectService;
import cz.auderis.flockweave.knowledge.FindingService;
import cz.auderis.flockweave.review.ReviewService;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@WithMockUser(username = "operator", roles = "ADMIN")
class ReviewTest {
    @Autowired private EnrollmentService enrollment;
    @Autowired private ProjectService projects;
    @Autowired private InvestigationService investigations;
    @Autowired private FindingService findings;
    @Autowired private ReviewService reviews;
    @Autowired private JsonMapper mapper;
    @Autowired private SupervisionController dashboard;

    @Test
    void shouldExposeOnlyTheBriefAndKeepDecisionsOnTheReviewedRevision() {
        final UUID project = projects.createProject("Review").id();
        final EnrollmentService.Access lead = member(project, "Lead");
        final EnrollmentService.Access reviewer = member(project, "Reviewer");
        final EnrollmentService.Access peer = member(project, "Peer");
        final UUID investigation = investigations.create(lead, "Restricted", "Private work", true).id();
        final FindingService.Claim claim = new FindingService.Claim("proof", "Private statement",
                "Limited range", "Private notes", null, null);
        final UUID revision = findings.publish(lead, investigation, null, claim).id();
        final UUID dependent = findings.publish(lead, investigation, null, new FindingService.Claim(
                "result", "Conclusion", "Range", "Notes", null, revision)).id();
        final UUID brief = reviews.release(lead, investigation, revision, reviewer.researcherId(), "Check this bound");
        assertThat(investigations.list(reviewer)).isEmpty();
        assertThatThrownBy(() -> findings.search(reviewer, investigation, "", "")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> reviews.assess(peer, brief, false, "Unauthorized")).isInstanceOf(IllegalArgumentException.class);
        assertThat(reviews.assess(reviewer, brief, true, "Missing endpoint").accepted()).isNull();
        assertThat(reviews.decide(lead, investigation, revision, false, "Private rationale").releases()
                .getFirst().assessments().getFirst().objection()).isTrue();
        final String released = mapper.writeValueAsString(reviews.briefs(reviewer));
        assertThat(released).contains("Check this bound", "Missing endpoint", "\"accepted\":false")
                .doesNotContain("Private", revision.toString(), lead.researcherId().toString(), investigation.toString());
        assertThat(reviews.history(lead, investigation, dependent).challenges()).containsExactly(List.of(dependent, revision));
        final UUID replacement = findings.publish(lead, investigation, revision, claim).id();
        assertThat(reviews.history(lead, investigation, replacement).decisions()).isEmpty();
        assertThat(reviews.briefs(reviewer)).hasSize(1);
        investigations.invite(lead, investigation, peer.researcherId(), true);
        assertThat(investigations.list(peer)).hasSize(1);
        investigations.invite(lead, investigation, peer.researcherId(), false);
        assertThat(investigations.list(peer)).isEmpty();
        assertThat(dashboard.supervision(project)).isEmpty();
        final UUID shared = investigations.create(lead, "Shared", "Project-wide").id();
        final UUID visible = findings.publish(lead, shared, null, claim).id();
        reviews.decide(lead, shared, visible, true, "Reviewed");
        assertThat(dashboard.supervision(project)).singleElement().satisfies(item -> {
            assertThat(item.id()).isEqualTo(shared);
            assertThat(item.findings().getFirst().decision()).isEqualTo("Accepted");
        });
    }

    private EnrollmentService.Access member(UUID project, String name) {
        final UUID researcher = projects.createResearcher(name).id();
        projects.addMember(project, researcher);
        final String proof = EnrollmentService.secret();
        final UUID id = enrollment.request("Test session", proof).id();
        enrollment.approve(id, project, researcher);
        final String token = enrollment.redeem(id, proof);
        return enrollment.authenticate(token).orElseThrow();
    }
}
