package cz.auderis.flockweave.organization.web;

import cz.auderis.flockweave.organization.ProjectService;
import cz.auderis.flockweave.organization.ResearcherSummary;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/** Operator researcher administration. */
@RestController
@RequestMapping("/api/researchers")
class ResearcherController {
    private final ProjectService service;

    ResearcherController(ProjectService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(operationId = "listResearchers")
    List<ResearcherSummary> listResearchers() {
        return service.listResearchers();
    }

    @PostMapping
    @Operation(operationId = "createResearcher")
    ResearcherSummary createResearcher(@Valid @RequestBody NameRequest request) {
        return service.createResearcher(request.name());
    }

    /** Researcher creation input. */
    record NameRequest(@NotBlank @Size(max = 200) String name) { }
}
