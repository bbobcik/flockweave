# Authoring skills and scoped instruction files

## Skill layout

- Put project skills in `.agents/skills/<name>/SKILL.md` with optional `agents/openai.yaml`.
- When native Claude skill discovery is requested, generate a pointer under `.claude/skills/<name>/SKILL.md` using the selected canonical skill layout. Verify that its target exists.
- Keep an existing `.github/skills` layout rather than maintaining two diverging copies of a skill.

## Frontmatter and description

- Follow the [Agent Skills specification](https://agentskills.io/specification): a lowercase kebab-case `name` equal to the folder name and a `description`; add other keys (`license`, `compatibility`, `metadata`) only when needed.
- Write the description in the third person, naming the domain and the trigger in the first 200 characters, because clients shorten long descriptions to fit the skill list.
- For the optional Codex adapter add `agents/openai.yaml` with `interface.display_name`, `interface.short_description`, `interface.default_prompt` (mentioning `$<name>`) and `policy.allow_implicit_invocation`.

## Body and references

- Keep the body short (aim under 200 lines; the specification allows 500) and limited to rules most tasks of that kind need.
- Move rarely needed procedures, long examples and variants into `references/` files linked directly from the body with a one-line condition for reading them; never chain references.
- Start any reference over 100 lines with a contents line.
- Write imperative, testable rules, give the reason for non-obvious ones, and show a short example where wording alone is ambiguous.
- Make every example follow the rules it illustrates, because agents copy examples more faithfully than they apply rules.

## Verification

- Verify one representative task and one similar task outside the skill's scope. Check activation and resulting behavior separately. Record unavailable host checks as unverified.

## Scoped instruction files

- Give each a `description` and a narrow `applyTo` glob, and state only rules that change behavior for those files.
- Do not paste generic templates from other ecosystems, such as blog front-matter rules, into a code repository.
