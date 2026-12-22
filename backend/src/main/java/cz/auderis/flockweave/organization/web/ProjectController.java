package cz.auderis.flockweave.organization.web;

import cz.auderis.flockweave.organization.ProjectService;
import cz.auderis.flockweave.organization.ProjectSummary;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.DeleteMapping;

import java.util.List;
import java.util.UUID;

/** Operator project administration. */
@RestController
@RequestMapping("/api/projects")
class ProjectController {
    private final ProjectService service;

    ProjectController(ProjectService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(operationId = "listProjects")
    List<ProjectSummary> listProjects() {
        return service.listProjects();
    }

    @PostMapping
    @Operation(operationId = "createProject")
    ProjectSummary createProject(@Valid @RequestBody NameRequest request) {
        return service.createProject(request.name());
    }

    @PostMapping("/{projectId}/members")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "addMember")
    void addMember(@PathVariable UUID projectId, @Valid @RequestBody MemberRequest request) {
        service.addMember(projectId, request.researcherId());
    }

    @DeleteMapping("/{projectId}/members/{researcherId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "removeMember")
    void removeMember(@PathVariable UUID projectId, @PathVariable UUID researcherId) {
        service.removeMember(projectId, researcherId);
    }
    /** Project creation input. */
    record NameRequest(@NotBlank @Size(max = 200) String name) { }
    /** Membership creation input. */
    record MemberRequest(@NotNull UUID researcherId) { }
}
