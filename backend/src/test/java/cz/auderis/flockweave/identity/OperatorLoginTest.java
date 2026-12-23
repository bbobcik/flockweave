package cz.auderis.flockweave.identity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OperatorLoginTest {
    @LocalServerPort
    private int port;
    @Autowired
    private OperatorRepository operators;
    @Autowired
    private PasswordEncoder passwords;

    @Test
    void shouldRestrictInitialLoginUntilFreshAuthentication() throws Exception {
        // Given
        final String initial = UUID.randomUUID().toString();
        final String replacement = UUID.randomUUID().toString();
        operators.deleteAll();
        operators.saveAndFlush(new OperatorAccount(passwords.encode(initial), true));
        final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        final URI base = URI.create("http://localhost:" + port);
        final HttpRequest projects = HttpRequest.newBuilder(base.resolve("/api/projects")).build();

        // When
        final int first = signIn(client, base, initial);
        final int blocked = client.send(projects, HttpResponse.BodyHandlers.discarding()).statusCode();
        final HttpRequest change = HttpRequest.newBuilder(base.resolve("/api/operator/password"))
                .header("Content-Type", "application/json")
                .header("X-CSRF-TOKEN", csrf(client, base))
                .POST(HttpRequest.BodyPublishers.ofString("{\"password\":\"" + replacement + "\"}"))
                .build();
        final int changed = client.send(change, HttpResponse.BodyHandlers.discarding()).statusCode();

        // Then
        assertThat(first).isEqualTo(204);
        assertThat(blocked).isEqualTo(403);
        assertThat(changed).isEqualTo(204);
        assertThat(client.send(projects, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(401);
        assertThat(signIn(client, base, initial)).isEqualTo(401);
        assertThat(signIn(client, base, replacement)).isEqualTo(204);
        assertThat(client.send(projects, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(200);
    }

    private static int signIn(HttpClient client, URI base, String password) throws Exception {
        final HttpRequest request = HttpRequest.newBuilder(base.resolve("/login"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("X-CSRF-TOKEN", csrf(client, base))
                .POST(HttpRequest.BodyPublishers.ofString("username=operator&password=" + password))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private static String csrf(HttpClient client, URI base) throws Exception {
        final HttpRequest status = HttpRequest.newBuilder(base.resolve("/api/operator")).build();
        final String body = client.send(status, HttpResponse.BodyHandlers.ofString()).body();
        final Matcher token = Pattern.compile("\"csrfToken\":\"([^\"]+)\"").matcher(body);
        assertThat(token.find()).isTrue();
        return token.group(1);
    }

    @Test
    void shouldRejectFailedLoginWithoutAccountDetails() throws Exception {
        final HttpClient client = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();
        final URI statusUri = URI.create("http://localhost:" + port + "/api/operator");
        final HttpRequest status = HttpRequest.newBuilder(statusUri).GET().build();
        final HttpResponse<String> statusResponse = client.send(status, HttpResponse.BodyHandlers.ofString());
        final Matcher token = Pattern.compile("\\\"csrfToken\\\":\\\"([^\\\"]+)\\\"").matcher(statusResponse.body());
        assertThat(token.find()).isTrue();
        final URI loginUri = URI.create("http://localhost:" + port + "/login");
        final HttpRequest login = HttpRequest.newBuilder(loginUri)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("X-CSRF-TOKEN", token.group(1))
                .POST(HttpRequest.BodyPublishers.ofString("username=unknown&password=incorrect"))
                .build();
        final HttpResponse<String> response = client.send(login, HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(401);
        assertThat(response.body()).doesNotContain("unknown", "operator", "password");
    }
}
