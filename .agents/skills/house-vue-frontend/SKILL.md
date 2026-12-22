---
name: house-vue-frontend
description: "House rules for Vue 3 and TypeScript frontends. Use when changing .vue files or frontend TypeScript: script setup, typed props, Pinia setup stores, generated clients, route state, i18n, Vitest, Playwright."
---

# Change Vue frontends

## Components

- Write every component with `<script setup lang="ts">` and strict TypeScript.
- Order blocks script, template, style, then an optional `<i18n>` block; keep a file's existing order when editing.
- Declare props and emits type-only with `defineProps<...>()` and `defineEmits<...>()` using tuple payloads, with `withDefaults()` for optional props; import types with `import type`.
- Write helpers as `function` declarations rather than arrow constants.
- Bridge `v-model` to store state with a typed computed getter and setter.
- Use `<style scoped>` and change global styles only in shared style files.

## State and data access

- Write Pinia stores in setup style, `defineStore('name', () => { ... })`, with `ref` state, `computed` getters and returned actions.
- Keep the whole store instance in components; use `storeToRefs()` only to destructure reactive fields.
- Call REST only from store actions or the single API module, through the generated OpenAPI client.
- Read environment and runtime configuration only through the central config module.
- Filter, sort and page on the server, and keep filters, sort, page and selection in the route so Back, Forward and reload reproduce the screen.
- Keep labels and tones for domain values in one model module, not inline in templates.

## Styling and text

- Take colors, spacing, type sizes and radii from design tokens (CSS custom properties); write no raw color values in components.
- Use real interactive elements with visible labels and focus, and keep AA contrast in every supported theme.
- Use `vue-i18n` through `useI18n()`, with component-owned strings in an inline `<i18n lang="yaml">` block where the project does so, covering the feature's locale set.

## Tooling and verification

- Install with `npm ci`; pin new runtime dependencies to exact versions.
- Follow the project's Prettier and ESLint configuration, with 2-space indentation; where `eslint.house.ts` exists, it enforces block order, `<script setup>`, macro order, function declarations, no bare template strings and described lint suppressions.
- Run the checks covering the affected behavior and the project's required gates. Reuse valid results for unaffected code.
- Add or run Playwright tests when routing, forms, the application shell or a label that tests select by changes.
- Test delayed and out-of-order responses, cancellation and navigation. Preserve focus and unsaved input when a stale load completes. Use isolated browsers and obtain explicit consent before live desktop interaction.
