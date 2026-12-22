package cz.auderis.flockweave.identity;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Creates the operator once, from an optional private password file. */
@Component
public class OperatorBootstrap {
    private final OperatorRepository operators;
    private final PasswordEncoder passwords;
    private final String passwordFile;

    OperatorBootstrap(OperatorRepository operators, PasswordEncoder passwords, @Value("${flockweave.bootstrap.password-file:}") String passwordFile) {
        this.operators = operators;
        this.passwords = passwords;
        this.passwordFile = passwordFile;
    }

    @PostConstruct
    void bootstrap() throws IOException {
        final String path = passwordFile;
        if (path == null || path.isBlank() || operators.existsById(1)) {
            return;
        }
        initialize(Path.of(path));
    }

    /** Initializes the account if it does not exist. */
    public void initialize(Path path) throws IOException {
        if (operators.existsById(1)) {
            return;
        }
        final String secret = Files.readString(path).stripTrailing();
        if (secret.isBlank()) {
            throw new IllegalStateException("Cannot initialize operator: password file is empty");
        }
        try {
            operators.saveAndFlush(new OperatorAccount(passwords.encode(secret)));
        } catch (DataIntegrityViolationException exception) {
            if (!operators.existsById(1)) {
                throw exception;
            }
        }
    }
}
