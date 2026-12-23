package cz.auderis.flockweave.integration.mcp;

import cz.auderis.flockweave.review.ReviewService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
record ReviewTools(ReviewService reviews) implements ResearchTools {
    @Override
    public List<Definition> definitions() {
        return List.of(
                define("release_brief", "Lead releases only this question to a reviewer. Exclude private information.",
                        (a, p) -> reviews.release(a, p.id("investigationId"), p.id("revisionId"), p.id("reviewerId"),
                                p.text("question")), "investigationId", "revisionId", "reviewerId", "question"),
                define("list_briefs", "Read your released questions and decisions. Prior exposure is unknown.",
                        (a, p) -> reviews.briefs(a)),
                define("assess_brief", "Record a reasoned assessment of a released question",
                        (a, p) -> reviews.assess(a, p.id("briefId"), p.flag("objection"), p.text("reason")),
                        "briefId", "objection", "reason"),
                define("decide_revision", "Lead records whether the project accepts this revision",
                        (a, p) -> reviews.decide(a, p.id("investigationId"), p.id("revisionId"),
                                p.flag("accepted"), p.text("rationale")), "investigationId", "revisionId", "accepted", "rationale"),
                define("review_history", "Read private assessments, decisions and challenged premise paths",
                        (a, p) -> reviews.history(a, p.id("investigationId"), p.id("revisionId")), "investigationId", "revisionId"));
    }
}
