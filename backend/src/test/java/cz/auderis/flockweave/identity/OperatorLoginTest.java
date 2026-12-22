package cz.auderis.flockweave.identity;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OperatorLoginTest {
    @LocalServerPort
    private int port;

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
