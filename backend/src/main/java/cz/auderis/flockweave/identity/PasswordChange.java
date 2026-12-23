package cz.auderis.flockweave.identity;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

/** Replaces only container-generated credentials. */
@Service
public class PasswordChange {
    private final OperatorRepository operators;
    private final PasswordEncoder passwords;

    PasswordChange(OperatorRepository operators, PasswordEncoder passwords) {
        this.operators = operators;
        this.passwords = passwords;
    }

    /** Rejects reuse and values outside the supported BCrypt input range. */
    @Transactional
    public boolean replace(String password) {
        if (password.isBlank() || password.codePointCount(0, password.length()) < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return false;
        }
        final OperatorAccount account = operators.findById(1).orElseThrow();
        return account.temporary() && !passwords.matches(password, account.passwordHash())
                && operators.replaceTemporary(passwords.encode(password)) == 1;
    }
}
