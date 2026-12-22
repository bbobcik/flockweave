---
name: house-docs-adr
description: "House rules for Markdown documentation. Use when writing or editing READMEs, guides, plans or ADRs: one sentence per line, kebab-case names, dated designs, ADR numbering and sections, diagrams as source."
---

# Write documentation and ADRs

## Placement and names

- Put development documentation in the repository's existing `doc/` or `docs/` directory; never create a second one.
- Name Markdown files in lowercase kebab-case; keep uppercase only for conventional files such as `README.md`, `AGENTS.md`, `CLAUDE.md`, `CHANGELOG.md` and `CONTRIBUTING.md`.
- Name specifications and design documents `YYYY-MM-DD-topic.md`, and track them only when the user asks.
- Keep private plans and hand-over notes under the verified ignored `.local/agents/YYMMDD-short-name/` at the project root. Use `task.md` for a continuing assignment. Preserve durable decisions separately in the appropriate project records.
- Keep a module's README next to the module and link to it instead of duplicating it.

## Style

- Write one sentence per line in new documents so diffs show sentence changes; keep an existing document's line-breaking style when editing it.
- Add no YAML front matter unless the document type requires it.
- Write for the intended audience and purpose. Exclude internal deliberations, irrelevant troubleshooting history and private context.
- Verify changed links, commands, identifiers and technical claims against their authoritative sources.

## ADRs

- Store ADRs as `doc/adr/NNNN-kebab-title.md` (or under `docs/`) with the next free zero-padded number, unless the repository already uses another scheme.
- Title the file `# ADR NNNN Title` and include `## Status`, `## Context`, `## Decision` and `## Consequences`; add evidence or reference sections only when they carry content.
- Record a deliberate architectural decision before or with the code that implements it.
- Supersede an accepted ADR with a new one instead of editing its decision.

## Diagrams

- Keep diagrams as source files (draw.io `.drawio` or Mermaid `.mmd`) next to the document that uses them, and use the project's diagram skill when one exists.

## Decision evidence

Distinguish proposals, acceptance, implementation and verified results. Update the affected documentation when knowledge changes. Preserve established local placement and avoid recording transient work as policy.
