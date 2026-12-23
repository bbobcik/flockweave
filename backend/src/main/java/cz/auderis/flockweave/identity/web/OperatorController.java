package cz.auderis.flockweave.identity.web;

import cz.auderis.flockweave.identity.PasswordChange;
import io.swagger.v3.oas.annotations.Parameter;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** Exposes session state and the CSRF token to the browser. */
@RestController
public class OperatorController {
    /** Browser session state for form login and subsequent writes. */
    public record OperatorStatus(boolean authenticated, String csrfToken, boolean passwordChangeRequired) {}

    private final PasswordChange passwords;

    OperatorController(PasswordChange passwords) {
        this.passwords = passwords;
    }

    /** New credentials for the operator. */
    public record PasswordRequest(@Nullable String password) {
        @Override
        public String toString() {
            return "PasswordRequest[redacted]";
        }
    }

    /** Completes first sign-in and requires a fresh authenticated session. */
    @PostMapping("/api/operator/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@RequestBody PasswordRequest body, HttpServletRequest request) {
        if (body.password() == null || !passwords.replace(body.password())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        request.getSession().invalidate();
    }

    /** Returns the current session status and its CSRF token. */
    @GetMapping("/api/operator")
    public OperatorStatus operator(@Parameter(hidden = true) @Nullable Authentication authentication,
            @Parameter(hidden = true) CsrfToken token) {
        return new OperatorStatus(authentication != null && authentication.isAuthenticated(),
                token.getToken(), authentication != null && authentication.getAuthorities().stream()
                        .anyMatch(role -> "ROLE_SETUP".equals(role.getAuthority())));
    }
}
