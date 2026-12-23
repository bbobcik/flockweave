package cz.auderis.flockweave.identity;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.Base64;

/** Creates the operator once. An explicit password file takes precedence. */
@Component
public class OperatorBootstrap {
    private final OperatorRepository operators;
    private final PasswordEncoder passwords;
    private final String passwordFile;
    private final boolean generate;

    OperatorBootstrap(OperatorRepository operators, PasswordEncoder passwords,
            @Value("${flockweave.bootstrap.password-file:}") String passwordFile,
            @Value("${flockweave.bootstrap.generate:false}") boolean generate) {
        this.operators = operators;
        this.passwords = passwords;
        this.passwordFile = passwordFile;
        this.generate = generate;
    }

    @PostConstruct
    void bootstrap() throws IOException {
        if (!passwordFile.isBlank()) {
            initialize(Path.of(passwordFile));
        } else if (generate && !operators.existsById(1)) {
            final byte[] random = new byte[24];
            new SecureRandom().nextBytes(random);
            final String secret = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
            if (create(secret, true)) {
                // Emit once to the container console, outside the application logging pipeline.
                System.out.println("Initial password for operator: " + secret);
            }
        }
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
        create(secret, false);
    }

    private boolean create(String secret, boolean temporary) {
        try {
            operators.saveAndFlush(new OperatorAccount(passwords.encode(secret), temporary));
            return true;
        } catch (DataIntegrityViolationException exception) {
            if (!operators.existsById(1)) {
                throw exception;
            }
            return false;
        }
    }
}
