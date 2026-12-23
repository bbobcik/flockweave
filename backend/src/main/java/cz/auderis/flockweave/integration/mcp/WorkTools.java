package cz.auderis.flockweave.integration.mcp;

import cz.auderis.flockweave.investigation.InvestigationService;
import cz.auderis.flockweave.work.TaskService;
import cz.auderis.flockweave.work.WorkAlerts;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
record WorkTools(InvestigationService investigations, TaskService tasks, WorkAlerts alerts) implements ResearchTools {
    @Override
    public List<Definition> definitions() {
        return List.of(
                define("work_alerts", "Read pending assignment and recovery notices", (a, p) -> alerts.pending(a)),
                define("acknowledge_alert", "Confirm receipt without changing assignment or progress",
                        (a, p) -> alerts.acknowledge(a, p.id("alertId")), "alertId"),
                define("create_investigation", "Open an investigation as its lead",
                        (a, p) -> investigations.create(a, p.text("title"), p.text("objective"), p.flag("limited")),
                        "title", "objective", "limited?"),
                define("set_audience", "Lead grants or removes personal access to a restricted investigation",
                        (a, p) -> investigations.invite(a, p.id("investigationId"), p.id("researcherId"), p.flag("grant")),
                        "investigationId", "researcherId", "grant"),
                define("list_investigations", "List accessible mandates", (a, p) -> investigations.list(a)),
                define("create_task", "Lead creates exclusive work. Costly tasks need manual release.",
                        (a, p) -> tasks.create(a, p.id("investigationId"), p.text("title"), p.text("description"),
                                p.number("priority", 50), p.flag("costly"), p.optionalId("directedTo"),
                                p.optionalId("parentId"), p.optionalId("prerequisiteId")),
                        "investigationId", "title", "description", "priority?", "costly?", "directedTo?",
                        "parentId?", "prerequisiteId?"),
                define("list_tasks", "Read current assignments, attempt history and checkpoint alerts",
                        (a, p) -> tasks.list(a, p.id("investigationId")), "investigationId"),
                define("redirect_task", "Lead sets priority and assignee. Omit directedTo to reopen. Include any current attemptId.",
                        (a, p) -> tasks.redirect(a, p.id("investigationId"), p.id("taskId"), p.optionalId("attemptId"),
                                p.optionalId("directedTo"), p.number("priority", 50), p.text("reason")),
                        "investigationId", "taskId", "attemptId?", "directedTo?", "priority", "reason"),
                define("claim_task", "Start work and commit to the next checkpoint",
                        (a, p) -> tasks.claim(a, p.id("investigationId"), p.id("taskId"), p.number("checkpointMinutes", 60)),
                        "investigationId", "taskId", "checkpointMinutes"),
                define("report_progress", "Report progress or submit the result for a decision",
                        (a, p) -> tasks.report(a, p.id("investigationId"), p.id("taskId"), p.id("attemptId"),
                                p.text("detail"), p.number("checkpointMinutes", 60), p.flag("finished")),
                        "investigationId", "taskId", "attemptId", "detail", "checkpointMinutes?", "finished?"),
                define("release_task", "Holder or lead ends an attempt and reopens work",
                        (a, p) -> tasks.release(a, p.id("investigationId"), p.id("taskId"), p.id("attemptId"), p.text("reason")),
                        "investigationId", "taskId", "attemptId", "reason"),
                define("resolve_task", "Lead records a decision on a reported attempt",
                        (a, p) -> tasks.resolve(a, p.id("investigationId"), p.id("taskId"), p.id("attemptId"), p.text("outcome")),
                        "investigationId", "taskId", "attemptId", "outcome"));
    }
}
