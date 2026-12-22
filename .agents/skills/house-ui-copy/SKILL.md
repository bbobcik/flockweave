---
name: house-ui-copy
description: "House rules for on-screen text in web and desktop apps. Use when adding or changing labels, buttons, dialogs, messages or empty and error states: terse, data-first, no coaching placeholders."
---

# Keep UI text terse and data-first

Prioritize data, labels and actions. Keep essential context visible.

## Text

- Use the shortest unambiguous field label.
- Name a button by its effect ("Dismiss request", "Keep my version").
- Use sentence case and plain domain words; keep internal terms and raw enum values off primary surfaces.
- Omit decorative and redundant prose. Explain an unfamiliar constraint or consequence only when the user needs it to act correctly.
- Use a placeholder only as a search field's label, never to restate a label or coach the user.
- Show counts and ranges as data ("12 records", "1–50").
- Give a dialog a message only for a consequence its title does not already state.

## Layout and interaction

- Keep at most one primary action per region, with the information needed for the decision next to it.
- Show each fact once per screen.
- Show human references and titles instead of UUIDs or database identifiers; put identifiers in tooltips or advanced views when useful.
- Choose time precision and presentation appropriate to the task. Show the applicable time zone when it affects interpretation.
- Offer Undo only when the operation supports reversal. Treat reversibility as unknown until verified. Reserve typed confirmation for destructive, irreversible actions.
- Disclose details progressively: the first view shows what it is, its state and the next step.
- Give repeated work keyboard shortcuts and show them in control titles.

## States and errors

- Distinguish loading, empty, unavailable and error states; never show an unavailable result as empty.
- State what failed and what the user can do next, using the same safe reason the log records.
- Pair every color with a text label.
- Remove redundant confirmations and rationale fields. Keep essential consequences, accessible names and recovery actions visible even when copy is concise.

## Verification

- Verify counts, failure reasons and available actions against actual application state. Omit unsupported details.
- Check the affected states, translations and accessible names. Verify that the user can identify the action and understand its consequences from the resulting interface.
