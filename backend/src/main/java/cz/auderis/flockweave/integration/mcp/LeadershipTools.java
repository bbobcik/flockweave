package cz.auderis.flockweave.integration.mcp;

import cz.auderis.flockweave.investigation.LeadershipService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
record LeadershipTools(LeadershipService leads) implements ResearchTools {
    @Override
    public List<Definition> definitions() {
        return List.of(
                define("nominate_lead", "Offer leadership. The nominee receives the title and instructions immediately.",
                        (a, p) -> leads.nominate(a, p.id("investigationId"), p.id("successorId"), p.text("instructions")),
                        "investigationId", "successorId", "instructions"),
                define("withdraw_nomination", "Withdraw the pending leadership offer",
                        (a, p) -> leads.withdraw(a, p.id("investigationId")), "investigationId"),
                define("list_handovers", "Read leadership offers addressed to you", (a, p) -> leads.offers(a)),
                define("accept_handover", "Acknowledge instructions and assume lead authority",
                        (a, p) -> leads.accept(a, p.id("offerId")), "offerId"),
                define("read_mandate", "Inspect current objective, appointments, handovers and proposals",
                        (a, p) -> leads.mandate(a, p.id("investigationId")), "investigationId"),
                define("propose_objective", "Request a change to the current objective",
                        (a, p) -> leads.propose(a, p.id("investigationId"), p.text("objective"), p.text("reason")),
                        "investigationId", "objective", "reason"),
                define("decide_proposal", "Lead accepts or declines a proposed objective",
                        (a, p) -> leads.decide(a, p.id("investigationId"), p.id("proposalId"), p.flag("accepted"), p.text("reason")),
                        "investigationId", "proposalId", "accepted", "reason"));
    }
}
