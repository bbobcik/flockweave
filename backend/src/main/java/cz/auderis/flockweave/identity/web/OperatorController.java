package cz.auderis.flockweave.identity.web;

import io.swagger.v3.oas.annotations.Parameter;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes session state and the CSRF token to the browser. */
@RestController
public class OperatorController {
    /** Browser session state for form login and subsequent writes. */
    public record OperatorStatus(boolean authenticated, String csrfToken) {}

    /** Returns the current session status and its CSRF token. */
    @GetMapping("/api/operator")
    public OperatorStatus operator(@Parameter(hidden = true) @Nullable Authentication authentication,
            @Parameter(hidden = true) CsrfToken token) {
        return new OperatorStatus(authentication != null && authentication.isAuthenticated(),
                token.getToken());
    }
}
