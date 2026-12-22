package cz.auderis.flockweave.identity.enrollment;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EnrollmentServiceTest {
    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    @Test
    void shouldRejectExpiredApproval() {
        // Given
        final var request = new Enrollment("Red", "digest", START);
        // When / Then
        assertThatThrownBy(() -> request.approve(UUID.randomUUID(), UUID.randomUUID(), START.plusSeconds(600)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void shouldAllowOnlyOneRedemptionAndKeepRevocationFinal() {
        // Given
        final var request = new Enrollment("Red", "digest", START);
        request.approve(UUID.randomUUID(), UUID.randomUUID(), START);
        // When
        request.redeem("digest", "credential", START);
        // Then
        assertThat(request.active()).isTrue();
        assertThatThrownBy(() -> request.redeem("digest", "second", START))
                .isInstanceOf(IllegalStateException.class);
        request.revoke(START);
        assertThat(request.active()).isFalse();
        assertThatThrownBy(() -> request.approve(UUID.randomUUID(), UUID.randomUUID(), START))
                .isInstanceOf(IllegalStateException.class);
    }
}
