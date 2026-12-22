# Frontend

Run `npm ci` and `npm run dev` with Node.js 24.12 or later in the 24.x line. The backend serves the production build.

`openapi.json` is a snapshot of the backend `/v3/api-docs` contract, with the environment-specific `servers` entry removed. After changing backend endpoints, replace the snapshot from the running backend, remove that entry, and run `npm run generate:api`. The generated client uses the dashboard's origin at runtime. Do not edit `src/api/generated` by hand. Spring Security handles form login and logout outside the controller contract; those calls live in `src/api.ts`.

Run `npm run type-check`, `npm run lint`, `npm run test:unit -- --run`, and `npm run build`. For the isolated browser workflow test, install the Playwright Chromium headless shell and run `CI=1 npx playwright test --project=chromium` using syntax appropriate for the shell.
