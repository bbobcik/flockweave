import comments from '@eslint-community/eslint-plugin-eslint-comments/configs'
import type { Linter } from 'eslint'

// House rules that `npm run lint` enforces; each message says what to write instead.
// The prose rules live in the house-vue-frontend skill.
export default [
  {
    // The OpenAPI generator writes here; its output follows the generator's style.
    name: 'house/generated',
    ignores: ['src/api/generated/**'],
  },
  comments.recommended,
  {
    name: 'house/lint-options',
    linterOptions: { reportUnusedDisableDirectives: 'error' },
  },
  {
    name: 'house/all-sources',
    files: ['**/*.{vue,ts,mts,tsx}'],
    rules: {
      '@eslint-community/eslint-comments/require-description': 'error',
      '@eslint-community/eslint-comments/no-unlimited-disable': 'error',
      'func-style': ['error', 'declaration'],
      'no-restricted-imports': [
        'error',
        {
          paths: [
            {
              name: 'axios',
              message: 'Call REST through the generated OpenAPI client from a store action or the API module.',
            },
          ],
        },
      ],
    },
  },
  {
    name: 'house/vue-components',
    files: ['**/*.vue'],
    rules: {
      'vue/block-order': ['error', { order: ['script', 'template', 'style', 'i18n'] }],
      'vue/component-api-style': ['error', ['script-setup']],
      'vue/define-macros-order': ['error', { order: ['defineProps', 'defineEmits'] }],
      'vue/no-bare-strings-in-template': 'error',
    },
  },
] satisfies Linter.Config[]
