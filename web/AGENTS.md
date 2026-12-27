# Web

Package: `@mastercookvn/web`. Read `docs/DESIGN_GUIDELINES.md` for UI conventions and `README.md` for setup.

## Structure

```text
src/
  app/                         Thin routes, layouts, metadata and route handlers
    (storefront)/              Customer-facing routes
    admin/                     Staff workspace
    globals.css                Design tokens and stylesheet imports
  features/<feature>/
    pages/                     Screen composition
    components/<group>/        Panels, forms and tables
    lib/                       Feature-specific logic
    <feature>.css              Feature styling
  components/
    ui/                        Shared controls and domain UI
    layout/                    Site and workspace shells
    icons/                     Custom SVG icons
    brand/                     Logo and mascot
    motion/                    Shared motion components
  constants/                   Routes, roles, permissions, states and labels
  config/                      Site metadata
  hooks/                       Shared client hooks
  models/                      Domain types and pure helpers shared across features
  lib/                         Shared logic, auth, environment, media helpers, demoStore
    api/                       Spring client, generated OpenAPI types, one module per backend feature
    backend/                   Stand-in backend: domain types, rules, state-diagram actions, selectors
  test/setup.ts                Vitest DOM setup
  proxy.ts                     Optimistic session redirects
```

## Conventions

- Organize by feature, not role. Route pages delegate to feature pages; feature pages compose panels. Move components to shared UI only when used across features.
- Use `@/` for `src/` imports and PascalCase component filenames. Default to Server Components; add `"use client"` only when needed. Preserve Suspense boundaries with Cache Components.
- No sample data. Records start empty and live in `lib/demoStore.ts` (localStorage) until the API exists: read with `useDemoState`, write with `updateDemoState`, and wait for `useDemoLoaded` before treating saved records as missing.
- `lib/backend/` mirrors the class and state diagrams until the Spring API exists. Actions are pure `(state, input, { now, actor }) => ActionOutcome`; call them from components with `dispatch(action, input, actor)` from `lib/backend/client.ts`, never by patching orders, meals, contracts or transactions directly. `reconcile` applies time-based transitions (hold expiry, activation, settlement close/reopen), and `BackendClock` runs it in both layouts. Keep business rules there, covered by `actions.test.ts` and `rules.test.ts`.
- Business parameters (TS01–TS27) are never hard-coded in UI text or rules: read `useBusinessSettings()` (or `state.businessSettings.values` in `lib/backend`) and pass them to rule functions. `DEFAULT_BUSINESS_SETTINGS` only seeds the store; the manager edits values in Cài đặt › Tham số. Contracts snapshot `terms` at issuance, so contract screens use `view.terms`/`termsOf`. `BUSINESS_RULES` holds the fixed spec rules that are not parameters.
- Times in `lib/backend` are `Instant` ISO strings with `+07:00`; build them with `toInstant(dd/MM/yyyy, HH:mm)` and show them with `formatInstant*`. Customers type times of day in `TimeInput` (digits shaped into 24-hour `HH:mm`) and pick dates in `EventDatePicker` (popover calendar with lunar days). The session cookie is httpOnly, so client code reads it through `GET /api/session` with `useSession()`.
- Report placeholders and webhook/cron work (payment notices, scheduled sweeps) have no real source yet; the QR screen's test button stands in for the payment notice. Replace them with API calls rather than adding fixtures. Test fixtures stay inside test files.
- Read the current date with `hooks/useToday` in client components; Cache Components rejects reading the time during prerender.
- Storefront search ignores tone marks through `lib/search.ts`. Catalog pages keep their query in `?q=` with `useSearchQuery`; the header search (`features/search`) links to `SITE_LINK` targets and calls `spotlight` on the `SITE_ANCHOR` id, so give any new searchable card or section its anchor id. Search is customer-side only.
- Keep routes, roles and labels in `constants/`. Workspace visibility uses `constants/permissions.ts`; tabs use `?tab=` and `useQueryParam`.
- There is no demo or dev login: sign-in always goes through Spring. `proxy.ts` redirects are not production authorization. Keep secrets and server-only modules out of client code.
- Reuse shared UI, custom icons and motion components. Forms use React Hook Form, Zod, `zodResolver` and shared validation from `lib/validation.ts`.
- Use design tokens, `cn()` and `cva`. Keep feature CSS local and import it through `globals.css`; update `lib/utils.ts` when adding typography tokens.
- Storefront type uses the semantic scale `--text-caption`, `body-sm`, `body`, `body-lg`, `title-sm`, `title`, `headline`, `display`, `hero`, each with a `--line-height` companion; spacing uses `--space-1` to `--space-9` (4/8/12/16/24/32/48/64/96). The px tokens (`--text-13-5`…) remain for the workspace scale only. Put `tabular-nums` on prices, tables and counts, not on `body`.
- The booking flow edits one meal at a time through `MealPager` (`features/booking/components/flow`) with arrows, per-meal tabs and a page-turn animation; `MealPagerProvider` keeps the open meal across steps and a blocked "Tiếp tục" jumps to the first meal with errors. New booking steps that list meals use it instead of stacking cards.
- Desktop support is sufficient. Verify changed UI in a desktop browser; mobile layouts and multi-viewport checks are not required.
- Online payment uses the backend's ordered signed SePay Sandbox form in the teaching deployment. Keep the button “Thanh toán”; never use a VietQR image as a checkout URL or mark success from a browser return. `/payment-return` polls authorized backend status. Credentials remain server-side; request lifetime is TS07 and retry keys remain stable.
- The contract export `/contracts/[number]/document` opens in a new tab outside both shells, so `app/contracts/layout.tsx` mounts `RemoteSync`. It prints the content recorded at issuance (`contract.issuedMeals`, `terms`, `termsText`, `issuedAt`) and appends applied addenda and cancelled meals.
- Store image `MediaKey` values, not URLs. Use `MediaImage` and media helpers; keep content photos out of Git and S3 credentials server-only.

## Backend API

- Read the deployment-provided API base URL from server-only environment variables at request time, not at module initialization. Do not hardcode it or set it through `NEXT_PUBLIC_*`, `next.config.*` `env`, rewrites, or redirects. `next build` must succeed without the URL or a running backend.
- Keep backend-dependent server work out of prerendering and `use cache` scopes. If it is not already gated by a request-time API, call `await connection()` before reading the URL or fetching. With Cache Components, put that work behind `<Suspense>` so the static shell can still prerender; do not use `dynamic = "force-dynamic"`.
- Browser requests go directly to Spring, not through a Next.js proxy. Provide the browser-reachable base URL through a request-time Next.js config endpoint with `Cache-Control: no-store`; expose only the public URL, never private URLs or secrets. Cross-origin requests require Spring to allow the frontend origin via CORS.
- Verify that the same build works with different runtime API URLs and that browser requests reach Spring directly.
- `API_PUBLIC_URL` (server-only) is served by `GET /api/config`. Browser code calls Spring only through `apiRequest` in `lib/api/client.ts`, which sends non-credentialed CORS (`credentials: "omit"`, no cookies or CSRF token, matching Spring's Bearer-only auth), adds `Idempotency-Key`, and throws `ApiError` for problem responses. Spring's allowed origins come from `app.cors.allowed-origins` (env `APP_CORS_ALLOWED_ORIGINS`, comma-separated).
- Auth follows Spring's Bearer-only contract (UC-TK-01/02): `registerCustomer`, `signIn`, `refreshTokens` and `signOut` in `lib/api/accountTokens.ts` are server-only and run through `serverApiRequest` (`lib/api/server.ts`). Keep the refresh token in the httpOnly `refresh_token` cookie via `saveLogin`/`clearLogin` (`lib/auth.ts`), never in browser JavaScript or localStorage. The browser gets a 15-minute access token from `POST /api/auth/token`, keeps it in memory, refreshes once across tabs (Web Locks; a replayed refresh token revokes the whole family) and retries a 401 once. Registration answers 201 `LoginTokens`, so it signs in like `signIn` (its 409 conflicts show their Vietnamese `detail` in the form alert). Call `forgetAccessToken()` after registering, signing in or out. The `session` cookie holds `sessionFromAccount(account)` for display and optimistic redirects only.
- `lib/api/schema.ts` is generated: run the backend with `api-review` and `pnpm -F @mastercookvn/web api:types`; never edit it by hand. Type calls with `QueryOf`, `BodyOf` and `ResultOf` from `lib/api/operations.ts`, keyed by Spring `operationId`.
- Endpoints live in `lib/api/<backend feature>.ts` (accounts, settings, catalog, booking, contracts, payments, staffing, reporting, attachments, equipment, inventory; every Spring operation has one, except the provider-only `POST /payment-notifications` webhook and the `api` profile's demo sign-in) as named functions. Features import these; components never call `fetch` directly. `docs/API_FEATURES.md` maps every Spring endpoint to its roles, wrapper, screen and switch status; update it when an endpoint or screen changes.
- Commands that require `Idempotency-Key` take the key as an argument: create it with `newIdempotencyKey()` once per user action and reuse it on retry.
- Errors surface as cards in the top-right corner (`components/ui/ErrorNotices`, mounted in the root layout; queue in `lib/errorNotices.ts`). `apiRequest` reports every failed command, `refreshRemote` and `useApiResource` report failed loads, and `showToast(message, "error")` lands in the same queue, which merges identical messages. Area and field names are translated in `lib/api/errorText.ts`; add the Vietnamese label there for a new resource path or request field.
- Number boxes must stay empty when cleared: whole counts use `CountInput`/`CountField` (`components/ui/CountInput`), money typed as text goes through `formatAmountText`. Never write `Number(event.target.value) || 0` back into a controlled input.
- Long lists turn pages, never scroll on: `DataTable` pages itself, other grids use `usePagination` with `Pagination` and a size from `constants/pagination.ts`. Storefront grids pass `focusIndex` from `useSpotlightTarget` so the header search can open a card on another page. Only the printed contract shows everything.
- Ingredient units are stored as codes (`g`, `ml`, `piece`); show and export them through `unitName` (`constants/inventory.ts`).
- Workspace pages: the topbar names the page, so list pages have no `PageHeader` (record pages only) and tabs have no heading; `PanelHeader` titles second blocks. A tab starts with one toolbar row: search and filters left, export then the primary action right. Tables pass `filters`, `actions`, `hint`, `notice` and `resetKey` to `DataTable`, other panels use `PanelToolbar`; status filters use `FilterSelect`. Long forms save from the sticky `.form-savebar`.
- The party calendar shows a week as the month grid's frame with Sáng and Chiều rows (`WeekCalendar`, split at 12:00 by start time in `features/dashboard/lib/calendarDates.ts`).
- Panels reading the shared records sit in `RemoteDataGate`, so they show a skeleton instead of "no data" before the first load.
- The topbar search (`WorkspaceSearch`, orders and contracts) shows only to roles that open orders. `/admin/meals` lists meals; link to a meal with `mealHref`, which picks the tab of its next step.
- KPI rows are `StatTile` inside `.stat-row`, with a label short enough for one line; a missing value shows a dash with an optional `hint`. Calculations read as `FormulaRow` (a ÷ b = c), record facts as `.fact-grid`. `FilterSelect` lists status names only, no counts. No summary lines such as "4 tiệc · 64 bàn", no counts beside headings, and no "·" separators anywhere in the UI.
- Popups portal into `useSurface()` (`components/layout/Surface.tsx`, provided by both shells), never `document.querySelector`: Next keeps the previous page mounted but hidden.
- Ingredient units are free text in `SuggestField`; `unitCode` stores the short code or the spelling already in use.
- Picking one record from a long list by typing uses `Combobox` (`components/ui`): it matches without tone marks, also while an IME composes. The dish recipe keeps its draft rules in `features/catalog/lib/recipeDraft.ts`; half-filled lines block saving.
- Food cost: the manager accepts a closed month's actual rate as the target in Chốt kỳ (`acceptFoodCostSuggestion`, effective at once). `loadRemoteState` reads `/business-settings` for managers only, because the public policy omits `targetFoodCost`. The revenue report filters by month only.
- List exports are `.xlsx` files through `ExportButton`: pass a Vietnamese `title` (it heads the sheet and names the file), full Vietnamese column names and raw numbers. `lib/xlsx` writes the file without a dependency; keep its style plain (black text, one grey header band).
- Show failures with `apiErrorMessage`, `ApiErrorState` and `applyFieldErrors` (Spring `meals[0].date` → form `meals.0.date`). `lib/api/errorText.ts` replaces any server text that is English or names code, so add a Vietnamese label or phrase there instead of showing it raw. API dates are `yyyy-MM-dd`; convert with `toIsoDate`/`fromIsoDate` from `lib/format.ts`.
- Some feature screens still read `demoStore` although the `api` profile now implements their endpoints (see `docs/API_FEATURES.md`). Switch a feature in one change and remove its `demoStore` usage then; do not keep both data sources.
- Switched: the storefront catalog (UC-DT-01: home featured dishes and sets, menu page, services page, header search dishes, sets and services) reads Spring through `useStorefrontCatalog` (`features/menu/lib/storefrontCatalog.ts`), which requests serving records only and shares one in-flight request; services have no photo in the API, so their cards show the icon. Categories are Spring records (id, name, sort order), not `DISH_CATEGORY_LABEL`. Dish photos use the API's `imageUrl` via the `src` prop of `MediaImage`/`MaskImage`. Internal accounts (UC-TK-03, Cài đặt › Tài khoản) read and write Spring through `useAccounts` (`features/settings/lib/useAccounts.ts`): create, edit roles, lock/unlock and password reset; the last-manager rule is checked in the UI and enforced by Spring. Equipment (UC-DM-05, UC-KHO-05..08: stock, purchases, damage handling, catalog) reads Spring through `features/equipment/lib/useEquipment.ts` on the shared `useApiResource` hook and `ApiResourceGate`; only the branch manager edits the catalog, and the API has no photos or delete (stop an item instead). The Đồ hư drawer shows the type's recent handlings, and the dashboard stock alert reads `belowMinimum` stock for the roles Spring lets read stock. Meal equipment issue/count screens still read `demoStore.equipment`: Spring needs real meals (PREPARING, active contract, reservations), which only exist once booking and contracts are implemented. Changing one's password (Cài đặt › Mật khẩu, `/account`) goes through `useChangePassword` (`features/auth/lib`); Spring revokes every login, this one included, so `endSessionAfterPasswordChange` clears the cookies and sends the user to sign in again. Ingredients (UC-DM-03, UC-KHO-01..04: catalog, monthly purchases, stocktake with first-period opening stock, closing with return/reopen reasons, price proposals and affected dishes) read Spring through `features/ingredients/lib/useInventory.ts`; Phiếu nhập, Kiểm kê and Chốt kỳ share the `?month=` (`yyyy-MM`) switcher, and a period without status is a draft. Booking, on-behalf orders, contract addenda and catalog admin (Thực đơn, whose dish recipes still read `demoStore.ingredients`) still read dishes, sets and services from `demoStore`; switch catalog admin together with booking, since the booking flow has no other catalog source. Run Spring with the `api` profile (and `JWT_SECRET`); without it every request answers 401.

## Scripts and Tests

Package scripts: `dev`, `build`, `start`, `lint`, `lint:fix`, `format`, `format:check`, `typecheck`, `test`, `test:run`, `test:coverage`, `api:types`.

- `typecheck` generates Next.js route types before checking TypeScript.
- Colocate `*.test.ts` and `*.test.tsx` tests. Use Vitest, jsdom and Testing Library.

<!-- BEGIN:nextjs-agent-upgrade -->

## Next.js upgrade reminders

Upgrade reminders emitted by this project's installed Next.js CLI during `next dev` or `next build` are part of the `experimental.agentUpgrade` workflow. Follow these reminders' instructions while respecting user instructions declining upgrades.

<!-- END:nextjs-agent-upgrade -->
