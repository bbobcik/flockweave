package cz.auderis.flockweave.identity.enrollment;

import cz.auderis.flockweave.investigation.InvestigationService;
import cz.auderis.flockweave.organization.ProjectService;
import cz.auderis.flockweave.work.TaskService;
import cz.auderis.flockweave.work.WorkAlerts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@WithMockUser(username = "operator", roles = "ADMIN")
class WorkTest {
    @Autowired private EnrollmentService enrollment;
    @Autowired private ProjectService projects;
    @Autowired private InvestigationService investigations;
    @Autowired private TaskService tasks;
    @Autowired private WorkAlerts alerts;
    @Autowired private JdbcTemplate jdbc;

    @Test
    void shouldAllowOnlyOneConcurrentClaim() throws Exception {
        // Given
        final UUID project = projects.createProject("Concurrent work").id();
        final EnrollmentService.Access lead = member(project, "Lead");
        final EnrollmentService.Access first = member(project, "First");
        final EnrollmentService.Access second = member(project, "Second");
        final UUID investigation = investigations.create(lead, "Race", "Coordinate work").id();
        final UUID task = tasks.create(lead, investigation, "Exclusive", "One owner", 1, false,
                null, null, null).id();
        final var start = new CountDownLatch(1);
        final Callable<Boolean> claimFirst = () -> claimAfter(start, first, investigation, task);
        final Callable<Boolean> claimSecond = () -> claimAfter(start, second, investigation, task);

        // When
        try (final var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            final Future<Boolean> firstResult = executor.submit(claimFirst);
            final Future<Boolean> secondResult = executor.submit(claimSecond);
            start.countDown();

            // Then
            assertThat(List.of(firstResult.get(), secondResult.get())).containsExactlyInAnyOrder(true, false);
        }
        assertThat(tasks.list(lead, investigation)).singleElement().satisfies(view -> {
            assertThat(view.state()).isEqualTo("ACTIVE");
            assertThat(view.history()).extracting(TaskService.Event::action).containsExactly("CREATED", "CLAIMED");
        });
    }

    @Test
    void shouldRejectAnOldAttemptAfterRecoveryAndReassignment() {
        // Given
        final UUID project = projects.createProject("Recovery work").id();
        final EnrollmentService.Access lead = member(project, "Lead");
        final EnrollmentService.Access first = member(project, "First");
        final EnrollmentService.Access second = member(project, "Second");
        final UUID investigation = investigations.create(lead, "Recovery", "Preserve history").id();
        final UUID task = tasks.create(lead, investigation, "Recover", "One owner", 1, false,
                null, null, null).id();
        final UUID oldAttempt = tasks.claim(first, investigation, task, 1).attemptId();
        jdbc.update("UPDATE fw_task SET checkpoint_at = ? WHERE id = ?",
                Timestamp.from(Instant.now().minusSeconds(86400)), task);

        // When
        tasks.recover();
        final UUID newAttempt = tasks.claim(second, investigation, task, 60).attemptId();

        // Then
        assertThat(newAttempt).isNotEqualTo(oldAttempt);
        assertThatThrownBy(() -> tasks.report(first, investigation, task, oldAttempt, "Late", 60, false))
                .isInstanceOf(IllegalStateException.class);
        assertThat(tasks.list(lead, investigation)).singleElement().satisfies(view -> {
            assertThat(view.state()).isEqualTo("ACTIVE");
            assertThat(view.attemptId()).isEqualTo(newAttempt);
            assertThat(view.history()).extracting(TaskService.Event::action)
                    .containsExactly("CREATED", "CLAIMED", "REMINDER", "ESCALATED", "REOPENED", "CLAIMED");
        });
    }

    @Test
    void shouldRequireManualInterventionForCostlyWorkAndSeparateReportingFromResolution() {
        final UUID project = projects.createProject("Costly").id();
        final EnrollmentService.Access lead = member(project, "Lead");
        final EnrollmentService.Access worker = member(project, "Worker");
        final UUID investigation = investigations.create(lead, "Costly", "No duplicates").id();
        final UUID task = tasks.create(lead, investigation, "Exclusive", "Run once", 1, true,
                worker.researcherId(), null, null).id();
        assertThatThrownBy(() -> tasks.claim(lead, investigation, task, 1)).isInstanceOf(IllegalStateException.class);
        final UUID attempt = tasks.claim(worker, investigation, task, 1).attemptId();
        jdbc.update("UPDATE fw_task SET checkpoint_at = ? WHERE id = ?", Instant.EPOCH, task);
        tasks.recover();
        tasks.recover();
        final TaskService.View active = tasks.list(lead, investigation).getFirst();
        assertThat(alerts.urgent(worker)).isTrue();
        assertThat(alerts.urgent(lead)).isTrue();
        final UUID reminder = alerts.pending(worker).getFirst().id();
        assertThatThrownBy(() -> alerts.acknowledge(lead, reminder)).isInstanceOf(IllegalArgumentException.class);
        assertThat(alerts.acknowledge(worker, reminder)).isTrue();
        assertThat(alerts.urgent(worker)).isFalse();
        assertThat(alerts.urgent(lead)).isTrue();
        assertThat(active.state()).isEqualTo("ACTIVE");
        assertThat(active.history()).extracting(TaskService.Event::action)
                .containsExactly("CREATED", "CLAIMED", "REMINDER", "ESCALATED");
        assertThat(tasks.report(worker, investigation, task, attempt, "Complete", 1, true).state()).isEqualTo("REPORTED");
        assertThatThrownBy(() -> tasks.resolve(worker, investigation, task, attempt, "Accept"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(tasks.resolve(lead, investigation, task, attempt, "Checked").state()).isEqualTo("RESOLVED");
    }

    private boolean claimAfter(CountDownLatch start, EnrollmentService.Access access, UUID investigation, UUID task)
            throws InterruptedException {
        start.await();
        try {
            tasks.claim(access, investigation, task, 60);
            return true;
        } catch (IllegalStateException e) {
            return false;
        }
    }

    private EnrollmentService.Access member(UUID project, String name) {
        final UUID researcher = projects.createResearcher(name).id();
        projects.addMember(project, researcher);
        final String proof = EnrollmentService.secret();
        final UUID id = enrollment.request("Test session", proof).id();
        enrollment.approve(id, project, researcher);
        final String token = enrollment.redeem(id, proof);
        return enrollment.authenticate(token).orElseThrow();
    }
}
