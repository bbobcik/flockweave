package cz.auderis.flockweave.identity.enrollment;

import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@Slf4j
class EnrollmentController {
    private final EnrollmentService service;

    EnrollmentController(EnrollmentService service) {
        this.service = service;
    }

    record Request(@NotBlank @Pattern(regexp = "[^\\p{C}]{1,80}") String label) {}
    record Approval(@NotNull UUID projectId, @NotNull UUID researcherId) {}

    @Hidden
    @PostMapping("/enroll")
    Map<String, Object> request(@Valid @RequestBody Request body) {
        final String proof = EnrollmentService.secret();
        final EnrollmentService.Pending pending = service.request(body.label(), proof);
        return Map.of("id", pending.id(), "expiresAt", pending.expiresAt(), "proof", proof);
    }

    @Hidden
    @PostMapping("/enroll/{id}/redeem")
    Map<String, String> redeem(@PathVariable UUID id, @RequestHeader("Authorization") String authorization) {
        if (!authorization.matches("Bearer [0-9a-f]{64}")) {
            throw new IllegalStateException("Invalid proof");
        }
        return Map.of("token", service.redeem(id, authorization.substring(7)));
    }

    @GetMapping("/api/enrollments")
    List<EnrollmentService.Pending> listEnrollments() {
        return service.pending();
    }

    @PostMapping("/api/enrollments/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void approveEnrollment(@PathVariable UUID id, @Valid @RequestBody Approval approval) {
        service.approve(id, approval.projectId(), approval.researcherId());
    }

    @GetMapping("/api/sessions")
    List<EnrollmentService.Session> listSessions() {
        return service.sessions();
    }

    @PostMapping("/api/sessions/{id}/revoke")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void revokeSession(@PathVariable UUID id) {
        service.revoke(id);
    }

    @ExceptionHandler(IllegalStateException.class)
    ProblemDetail unavailable() {
        LOG.warn("Enrollment or session change rejected because the grant is unavailable");
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "The request is unavailable. Refresh the list and check project membership.");
    }
}
