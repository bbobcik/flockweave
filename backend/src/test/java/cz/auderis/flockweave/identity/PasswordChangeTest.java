package cz.auderis.flockweave.identity;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class PasswordChangeTest {
    @Autowired
    private OperatorRepository operators;
    @Autowired
    private PasswordChange change;
    @Autowired
    private PasswordEncoder encoder;

    @Test
    void shouldAcceptOnlyOneReplacementOfGeneratedPassword() {
        // Given
        operators.deleteAll();
        operators.saveAndFlush(new OperatorAccount(encoder.encode("temporary-secret"), true));

        // When
        final boolean reused = change.replace("temporary-secret");
        final boolean changed = change.replace("new-long-password");
        final boolean stale = change.replace("stale-session-secret");

        // Then
        assertThat(reused).isFalse();
        assertThat(changed).isTrue();
        assertThat(stale).isFalse();
        final OperatorAccount account = operators.findById(1).orElseThrow();
        assertThat(account.temporary()).isFalse();
        assertThat(encoder.matches("new-long-password", account.passwordHash())).isTrue();
    }
}
