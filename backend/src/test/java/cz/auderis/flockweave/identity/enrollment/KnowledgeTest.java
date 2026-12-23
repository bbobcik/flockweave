package cz.auderis.flockweave.identity.enrollment;

import cz.auderis.flockweave.investigation.InvestigationService;
import cz.auderis.flockweave.knowledge.FindingService;
import cz.auderis.flockweave.knowledge.KnowledgeService;
import cz.auderis.flockweave.organization.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@WithMockUser(username = "operator", roles = "ADMIN")
class KnowledgeTest {
    @TempDir static Path artifactRoot;

    @Autowired private EnrollmentService enrollment;
    @Autowired private ProjectService projects;
    @Autowired private InvestigationService investigations;
    @Autowired private KnowledgeService knowledge;
    @Autowired private FindingService findings;

    @DynamicPropertySource
    static void artifactProperties(DynamicPropertyRegistry registry) {
        registry.add("flockweave.artifacts.root", () -> artifactRoot.toString());
    }

    @Test
    void shouldPreserveVersionsVerifyContentAndDenyAnotherProject() throws Exception {
        final UUID project = projects.createProject("Evidence project").id();
        final EnrollmentService.Access lead = member(project, "Evidence lead");
        final UUID investigation = investigations.create(lead, "Evidence", "Preserve versions").id();
        final UUID otherProject = projects.createProject("Other project").id();
        final EnrollmentService.Access outsider = member(otherProject, "Outsider");
        final String original = Base64.getEncoder().encodeToString("original".getBytes(StandardCharsets.UTF_8));
        final String revised = Base64.getEncoder().encodeToString("revised".getBytes(StandardCharsets.UTF_8));

        final KnowledgeService.Version first = knowledge.store(lead, investigation, "certificate", original, null);
        final KnowledgeService.Version second = knowledge.store(lead, investigation, "certificate", revised,
                first.artifactId());

        assertThat(second.id()).isNotEqualTo(first.id());
        assertThat(second.artifactId()).isEqualTo(first.artifactId());
        assertThat(knowledge.list(lead, investigation)).extracting(KnowledgeService.Version::id)
                .containsExactlyInAnyOrder(first.id(), second.id());
        assertThat(knowledge.read(lead, investigation, first.id())).isEqualTo(original);
        assertThat(knowledge.read(lead, investigation, second.id())).isEqualTo(revised);
        assertThatThrownBy(() -> knowledge.read(outsider, investigation, first.id()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> knowledge.list(outsider, investigation))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> knowledge.store(outsider, investigation, "forbidden", revised, null))
                .isInstanceOf(IllegalArgumentException.class);

        final FindingService.Claim claim = new FindingService.Claim("experiment", "Checked through 50",
                "Positive inputs", "fixture", first.id(), null);
        final FindingService.Revision initial = findings.publish(lead, investigation, null, claim);
        final FindingService.Claim extension = new FindingService.Claim("experiment", "Checked through 100",
                "Positive inputs", "second run", second.id(), null);
        final FindingService.Revision next = findings.publish(lead, investigation, initial.id(), extension);
        assertThat(next.findingId()).isEqualTo(initial.findingId());
        assertThat(next.number()).isEqualTo(2);
        assertThat(findings.search(lead, investigation, "THROUGH 50", "experiment")).containsExactly(initial);
        assertThatThrownBy(() -> findings.publish(lead, investigation, initial.id(), extension))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> findings.require(outsider, investigation, initial.id()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(knowledge.read(lead, investigation, first.id())).isEqualTo(original);
        Files.writeString(artifactRoot.resolve(first.digest()), "tampered", StandardCharsets.UTF_8);
        assertThatThrownBy(() -> knowledge.read(lead, investigation, first.id()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("integrity");
        assertThat(knowledge.read(lead, investigation, second.id())).isEqualTo(revised);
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
