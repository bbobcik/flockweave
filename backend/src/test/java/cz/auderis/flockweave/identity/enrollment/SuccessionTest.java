package cz.auderis.flockweave.identity.enrollment;

import cz.auderis.flockweave.investigation.InvestigationService;
import cz.auderis.flockweave.organization.ProjectService;
import cz.auderis.flockweave.investigation.LeadershipService;
import cz.auderis.flockweave.work.TaskService;
import cz.auderis.flockweave.communication.CommunicationService;
import cz.auderis.flockweave.communication.Kind;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@WithMockUser(username = "operator", roles = "ADMIN")
class SuccessionTest {
    @Autowired private EnrollmentService enrollment;
    @Autowired private ProjectService projects;
    @Autowired private InvestigationService investigations;
    @Autowired private TaskService tasks;
    @Autowired private LeadershipService leads;
    @Autowired private CommunicationService messages;

    @Test
    void shouldTransferOnlyThePositionAndInvalidateFormerAuthority() {
        final UUID project = projects.createProject("Continuity").id();
        final EnrollmentService.Access lead = member(project, "Lead");
        final EnrollmentService.Access next = member(project, "Next");
        final EnrollmentService.Access peer = member(project, "Peer");
        final UUID scope = investigations.create(lead, "Study", "Original", true).id();
        final UUID personal = investigations.create(peer, "Private", "Other", true).id();
        investigations.invite(peer, personal, lead.researcherId(), true);
        messages.send(peer, UUID.randomUUID(), lead.researcherId(), Kind.MESSAGE, false, "Personal", null);
        final UUID task = tasks.create(lead, scope, "Pending", "Check", 10, true, lead.researcherId(), null, null).id();
        final UUID proposal = leads.propose(lead, scope, "Revised", "Follow evidence");
        final UUID offer = leads.nominate(lead, scope, next.researcherId(), "Read the pending report");
        assertThat(investigations.list(next)).isEmpty();
        assertThat(leads.offers(next)).extracting(LeadershipService.Offer::id).containsExactly(offer);
        assertThatThrownBy(() -> leads.accept(peer, offer)).isInstanceOf(IllegalArgumentException.class);
        final LeadershipService.Mandate mandate = leads.accept(next, offer);
        assertThat(mandate.investigation().objective()).isEqualTo("Original");
        assertThat(mandate.terms()).hasSize(2);
        assertThat(mandate.terms().getFirst().end()).isEqualTo(mandate.terms().getLast().start());
        assertThat(mandate.handovers().getFirst().instructions()).isEqualTo("Read the pending report");
        assertThat(tasks.list(next, scope).getFirst().id()).isEqualTo(task);
        assertThat(tasks.list(next, scope).getFirst().directedTo()).isEqualTo(lead.researcherId());
        assertThatThrownBy(() -> leads.decide(lead, scope, proposal, true, "Late")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> leads.accept(next, offer)).isInstanceOf(IllegalArgumentException.class);
        assertThat(leads.decide(next, scope, proposal, true, "Approved").investigation().objective()).isEqualTo("Revised");
        assertThat(investigations.list(next)).extracting(InvestigationService.View::id).containsExactly(scope);
        assertThat(messages.inbox(next, 10)).isEmpty();
        assertThat(messages.inbox(lead, 10)).hasSize(1);
        tasks.redirect(next, scope, task, null, next.researcherId(), 75, "Resume after succession");
        final UUID attempt = tasks.claim(next, scope, task, 60).attemptId();
        assertThatThrownBy(() -> tasks.redirect(next, scope, task, null, null, 50, "Stale edit"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(tasks.redirect(next, scope, task, attempt, null, 40, "Reopen").state()).isEqualTo("OPEN");
        assertThatThrownBy(() -> tasks.report(next, scope, task, attempt, "Late", 10, true))
                .isInstanceOf(IllegalStateException.class);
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
