package cz.auderis.flockweave.identity.enrollment;

import cz.auderis.flockweave.communication.CommunicationService;
import cz.auderis.flockweave.communication.InboxWait;
import cz.auderis.flockweave.communication.Kind;
import cz.auderis.flockweave.communication.Message;
import cz.auderis.flockweave.organization.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@WithMockUser(username = "operator", roles = "ADMIN")
class CommunicationServiceTest {
    @Autowired private EnrollmentService enrollment;
    @Autowired private ProjectService projects;
    @Autowired private CommunicationService communication;
    @Autowired private InboxWait inbox;

    @Test
    void shouldPrioritizeUrgentItemsAndOnlyDeliverTheRequestedPage() {
        final UUID project = projects.createProject("Inbox priority").id();
        final UUID alice = projects.createResearcher("First").id();
        final UUID bob = projects.createResearcher("Second").id();
        projects.addMember(project, alice);
        projects.addMember(project, bob);
        final EnrollmentService.Access sender = grant(project, alice);
        final EnrollmentService.Access recipient = grant(project, bob);
        communication.send(sender, UUID.randomUUID(), bob, Kind.MESSAGE, false, "Later", null);
        final Message urgent = communication.send(sender, UUID.randomUUID(), bob, Kind.MESSAGE, true, "Now", null);
        assertThat(inbox.receive(recipient, 1, 0)).extracting(Message::id).containsExactly(urgent.id());
        assertThat(communication.activity(project)).filteredOn(message -> message.deliveredAt() == null)
                .extracting(Message::body).containsExactly("Later");
        assertThatThrownBy(() -> inbox.receive(recipient, 1, 21)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldScopeDeliverAcknowledgeAndCheckRevocation() {
        final UUID project = projects.createProject("Communication project").id();
        final UUID alice = projects.createResearcher("Alice").id();
        final UUID bob = projects.createResearcher("Bob").id();
        final UUID outsider = projects.createResearcher("Outsider").id();
        projects.addMember(project, alice);
        projects.addMember(project, bob);
        final EnrollmentService.Access a = grant(project, alice);
        final EnrollmentService.Access b = grant(project, bob);
        final UUID clientId = UUID.randomUUID();
        final Message request = communication.send(a, clientId, bob, Kind.REQUEST, true, "Please review", null);
        assertThat(communication.send(a, clientId, bob, Kind.REQUEST, true, "Please review", null).id())
                .isEqualTo(request.id());
        assertThatThrownBy(() -> communication.send(a, clientId, bob, Kind.REQUEST, true, "Different", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> communication.send(a, UUID.randomUUID(), outsider, Kind.MESSAGE, false, "No", null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(communication.hasUrgent(b)).isTrue();
        assertThat(communication.inbox(b, 10)).singleElement().satisfies(message -> {
            assertThat(message.id()).isEqualTo(request.id());
            assertThat(message.deliveredAt()).isNotNull();
        });
        assertThatThrownBy(() -> communication.acknowledge(a, request.id())).isInstanceOf(IllegalArgumentException.class);
        assertThat(communication.acknowledge(b, request.id()).acknowledgedAt()).isNotNull();
        assertThat(communication.acknowledge(b, request.id()).acknowledgedAt()).isNotNull();
        assertThat(communication.hasUrgent(b)).isFalse();
        assertThat(communication.inbox(b, 10)).isEmpty();
        final Message response = communication.send(b, UUID.randomUUID(), alice, Kind.RESPONSE, false,
                "Done", request.id());
        assertThat(response.replyTo()).isEqualTo(request.id());
        assertThatThrownBy(() -> communication.send(a, UUID.randomUUID(), bob, Kind.RESPONSE, false,
                "Bad response", request.id())).isInstanceOf(IllegalArgumentException.class);
        enrollment.revoke(a.id());
        assertThatThrownBy(() -> communication.inbox(a, 10)).isInstanceOf(RuntimeException.class);
        assertThat(communication.activity(project)).hasSize(2);
    }

    @Test
    void shouldSerializeConcurrentIdenticalSends() throws Exception {
        final UUID project = projects.createProject("Concurrent communication").id();
        final UUID alice = projects.createResearcher("Sender").id();
        final UUID bob = projects.createResearcher("Recipient").id();
        projects.addMember(project, alice);
        projects.addMember(project, bob);
        final EnrollmentService.Access access = grant(project, alice);
        final UUID clientId = UUID.randomUUID();
        final Callable<Message> send = () -> communication.send(access, clientId, bob, Kind.MESSAGE,
                false, "Same request", null);
        try (final var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            final List<Future<Message>> results = executor.invokeAll(List.of(send, send));
            assertThat(results.getFirst().get().id()).isEqualTo(results.getLast().get().id());
        }
        assertThat(communication.activity(project)).hasSize(1);
    }

    private EnrollmentService.Access grant(UUID project, UUID researcher) {
        final String proof = EnrollmentService.secret();
        final UUID id = enrollment.request("Test session", proof).id();
        enrollment.approve(id, project, researcher);
        final String token = enrollment.redeem(id, proof);
        return enrollment.authenticate(token).orElseThrow();
    }
}
