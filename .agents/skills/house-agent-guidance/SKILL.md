---
name: house-agent-guidance
description: "House rules for agent guidance. Use when editing AGENTS.md, CLAUDE.md, instruction files, skills, agent settings, hooks or .mcp.json: canonical AGENTS.md, portable skills, secret deny rules, no drift."
---

# Write agent guidance for a repository

Guidance competes with code for the agent's context, so every line must change behavior that the agent would otherwise get wrong.

## Files and roles

- Make the root `AGENTS.md` the canonical contract; add nested `AGENTS.md` files only for subtrees with different rules, such as a frontend.
- Keep host imports and metadata optional. Link each applicable local skill explicitly so a reader can use it without automatic discovery.
- Put always-applicable rules in `AGENTS.md`, task-specific procedures in skills, and rarely needed detail in skill references.
- Before creating or editing a skill or scoped instruction file, read [skill authoring](references/skill-authoring.md).

## AGENTS.md content

- State the project purpose in one or two sentences and map the modules and their boundaries.
- List only the rules that change agent behavior in this repository, one rule per bullet, verifiable where possible.
- Name the build, test and verification entry points; keep machine-specific paths, shells and tool locations in untracked local configuration.
- State the commit subject format and link deeper documents (architecture, database protocol, GUI contract) instead of copying them.
- Keep scoped rules and deliberate local exceptions authoritative. Preserve their reasons when refreshing the shared block.

## Agent settings, hooks and MCP servers

- Review tracked `.claude/settings.json`, hooks, `.mcp.json` and other agent configuration like code, because they run commands and grant tools with the user's rights.
- For projects using Claude settings, keep deny rules for reading secret files, such as `Read(./**/.env)` and `Read(./**/*.pem)`, in the tracked Claude Code settings; they guard the file tools and recognized shell commands, not every program, so they complement the rule against reading secrets.
- Never allow, in tracked settings, broad shell patterns, network tools or MCP servers that a new contributor has not reviewed; put personal allowances in the untracked local settings.

## Keep guidance honest

- Compare current code with the house skills before recording any "observed convention", because agent-written code may already have drifted.
- Apply explicit guidance over incidental drift. Ask only when authoritative sources leave a consequential question unresolved.
- Remove stale or duplicated guidance instead of adding exceptions to it.
- Consider a check for recurring corrections when the project approves it. Retain judgment and scope in the guidance.
