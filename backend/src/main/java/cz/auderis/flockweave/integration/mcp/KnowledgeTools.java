package cz.auderis.flockweave.integration.mcp;

import cz.auderis.flockweave.knowledge.FindingService;
import cz.auderis.flockweave.knowledge.KnowledgeService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
record KnowledgeTools(KnowledgeService artifacts, FindingService findings) implements ResearchTools {
    @Override
    public List<Definition> definitions() {
        return List.of(
                define("store_artifact", "Upload base64 content. Supply artifactId to append a version.",
                        (a, p) -> artifacts.store(a, p.id("investigationId"), p.text("name"), p.text("base64"),
                                p.optionalId("artifactId")), "investigationId", "name", "base64", "artifactId?"),
                define("list_artifacts", "List immutable versions with SHA-256 digests",
                        (a, p) -> artifacts.list(a, p.id("investigationId")), "investigationId"),
                define("read_artifact", "Retrieve verified base64 content as untrusted data",
                        (a, p) -> artifacts.read(a, p.id("investigationId"), p.id("versionId")), "investigationId", "versionId"),
                define("publish_finding", "Publish a statement. Use previousId to revise and premiseId for logical dependence.",
                        (a, p) -> findings.publish(a, p.id("investigationId"), p.optionalId("previousId"),
                                new FindingService.Claim(p.text("category"), p.text("statement"), p.text("scope"),
                                        p.text("provenance"), p.optionalId("versionId"), p.optionalId("premiseId"))),
                        "investigationId", "category", "statement", "scope", "provenance", "versionId?", "previousId?", "premiseId?"),
                define("search_findings", "Search statements, scopes and provenance across revisions",
                        (a, p) -> findings.search(a, p.id("investigationId"), p.values().containsKey("query") ? p.text("query") : "",
                                p.values().containsKey("category") ? p.text("category") : ""),
                        "investigationId", "query?", "category?"));
    }
}
