package cz.auderis.flockweave.identity.enrollment;

import cz.auderis.flockweave.organization.ProjectService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@WithMockUser(username = "operator", roles = "ADMIN")
class SessionToolsTest {
    @Autowired private EnrollmentService grants;
    @Autowired private ProjectService projects;
    @LocalServerPort private int port;
    @Autowired private JdbcTemplate database;

    @Test
    void shouldKeepAttributableDecisionsAfterRevocation() {
        // Given
        final UUID researcher = projects.createResearcher("A").id();
        final UUID project = projects.createProject("Blue").id();
        projects.addMember(project, researcher);
        final String proof = EnrollmentService.secret();
        final UUID id = grants.request("Visit", proof).id();
        // When
        grants.approve(id, project, researcher);
        grants.redeem(id, proof);
        grants.revoke(id);
        grants.revoke(id);
        // Then
        assertThat(database.queryForList(
                "select action_code from fw_decision where enrollment_id = ? and actor = 'operator'",
                String.class, id)).containsExactlyInAnyOrder("APR", "REV");
    }

    @Test
    void shouldIsolateConcurrentClientsAndRejectRevokedCredentials() throws Exception {
        // Given
        final UUID researcher = projects.createResearcher("Casey").id();
        final UUID project = projects.createProject("Red").id();
        projects.addMember(project, researcher);
        final String proof = EnrollmentService.secret();
        final UUID id = grants.request("First", proof).id();
        grants.approve(id, project, researcher);
        final UUID peer = grants.request("Second", proof).id();
        grants.approve(peer, project, researcher);
        final String other = grants.redeem(peer, proof);
        final Callable<String> redeem = () -> {
            try {
                return grants.redeem(id, proof);
            } catch (IllegalStateException rejected) {
                return "";
            }
        };
        // When
        try (final var executor = Executors.newVirtualThreadPerTaskExecutor();
                final HttpClient client = HttpClient.newHttpClient()) {
            final List<java.util.concurrent.Future<String>> results = executor.invokeAll(List.of(redeem, redeem));
            final String first = results.getFirst().get();
            final String second = results.getLast().get();
            // Then
            assertThat(first.isEmpty()).isNotEqualTo(second.isEmpty());
            final String token = first + second;
            assertThat(call(client, "", "{}").statusCode()).isEqualTo(401);
            assertThat(call(client, token, "{}").body()).contains(id.toString()).doesNotContain(peer.toString());
            assertThat(call(client, token, "{\"researcherId\":\"fake\"}").body()).doesNotContain(id.toString());
            grants.revoke(id);
            assertThat(call(client, token, "{}").statusCode()).isEqualTo(401);
            assertThat(call(client, other, "{}").body()).contains(peer.toString());
            projects.removeMember(project, researcher);
            assertThat(call(client, other, "{}").statusCode()).isEqualTo(401);
            projects.addMember(project, researcher);
            assertThat(call(client, other, "{}").statusCode()).isEqualTo(401);
        }
    }

    @Test
    void shouldSignalUrgentRequestsUntilAcknowledged() throws Exception {
        // Given
        final UUID project = projects.createProject("Trial").id();
        final UUID alice = projects.createResearcher("Alice").id();
        final UUID bob = projects.createResearcher("Bob").id();
        final String sender = enroll(project, alice);
        final String receiver = enroll(project, bob);
        final String body = """
                {"clientId":"%s","recipientId":"%s","kind":"REQUEST","urgent":true,"body":"Review proof"}
                """.formatted(UUID.randomUUID(), bob);
        try (final HttpClient client = HttpClient.newHttpClient()) {
            // When
            final String sent = tool(client, sender, "send_message", body).body();
            // Then
            assertThat(sent).contains("Review proof");
            assertThat(tool(client, receiver, "check_notifications", "{}").body())
                    .contains("additionalContext").doesNotContain("Review proof");
            assertThat(tool(client, receiver, "inbox", "{}").body()).contains("Review proof");
            final UUID id = database.queryForObject("select id from fw_communication where project_id = ?", UUID.class, project);
            final String ack = "{\"messageId\":\"" + id + "\"}";
            assertThat(tool(client, receiver, "acknowledge", ack).body()).contains("acknowledgedAt");
            assertThat(tool(client, receiver, "check_notifications", "{}").body()).doesNotContain("additionalContext");
        }
    }

    private String enroll(UUID project, UUID researcher) {
        projects.addMember(project, researcher);
        final String proof = EnrollmentService.secret();
        final UUID id = grants.request("Trial", proof).id();
        grants.approve(id, project, researcher);
        return grants.redeem(id, proof);
    }

    private HttpResponse<String> call(HttpClient client, String token, String arguments) throws Exception {
        return tool(client, token, "session_info", arguments);
    }

    private HttpResponse<String> tool(HttpClient client, String token, String name, String arguments) throws Exception {
        final String body = """
                {"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"%s","arguments":%s}}
                """.formatted(name, arguments);
        final HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/mcp"))
                .header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        if (!token.isEmpty()) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }
}
