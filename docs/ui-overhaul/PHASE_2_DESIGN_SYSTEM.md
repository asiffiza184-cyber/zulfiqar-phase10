# ZULFIQAR E SPORTS — Phase 2 Design System

**Baseline:** Phase 1 source audit, app version `0.31.0-major-scoring`  
**Scope:** reusable visual system and page-layout standards. This phase does not add tournament modes, alter scoring, or migrate the database.

## 1. Product design direction

The app is an admin-only tournament and player-record manager. The interface must prioritize fast data entry, clear review, safe editing, and readable results. It must not look like a social feed or a live-game companion.

Visual direction:

- AMOLED black canvas with charcoal surfaces.
- Crimson is reserved for the primary action and destructive/error emphasis.
- Gold is a restrained brand accent, not a color for every label.
- Text contrast and readable body sizes take priority over decorative effects.
- No tiny icon-only controls for important tasks.
- A page should have one clear primary task and enough vertical breathing room.

## 2. Implemented design tokens

| Token group | Values / purpose |
|---|---|
| Background | `#08090C` |
| Surface | `#11141A` |
| Raised surface | `#191E27` |
| Overlay surface | `#202631` |
| Border | `#2A303B` |
| Primary crimson | `#DC2948` |
| Deep crimson | `#981D35` |
| Gold accent | `#D9B36B` |
| Primary text | `#F4F5F7` |
| Muted text | `#A0A8B4` |
| Success / warning / error / info | Dedicated semantic colors in `ZfqColors` |
| Spacing | Shared scale from 2dp to 28dp in `ZfqSpacing` |
| Touch target | 48dp minimum standard |
| Primary action | 54dp height |
| Shapes | Shared control, card, feature-card, dialog and pill shapes in `ZfqShapes` |

Typography is centralized in `ZulfiqarTheme` using a consistent title, body and label scale. Screens should consume Material typography roles rather than inventing independent font sizes for each component.

## 3. Reusable components implemented

`ui/components/ZfqDesignSystem.kt` now provides:

- `ZfqPageHeader`: consistent page title, optional subtitle and back action.
- `ZfqSectionHeading`: clear hierarchy for sections.
- `ZfqPrimaryButton`: consistent full-width, 54dp primary action with optional icons.
- `ZfqSecondaryButton`: outlined secondary action with a 48dp minimum height.
- `ZfqActionCard`: full-row navigation/action card with icon, title, description and chevron.
- `ZfqMetricCard`: consistent numeric summary tile.
- `ZfqStatusBadge`: restrained status indicator.
- `ZfqConfirmDialog`: common confirmation dialog for short, reversible or destructive actions.

Existing shared `SurfaceCard`, `EmptyState`, `StatusPill`, `SectionHeading`, `BrandHeader` and `ScreenTitleBar` have been aligned to the new tokens. The Home primary action and overview metrics now use the shared components.

## 4. Page layout standards

Every important workflow gets a dedicated destination. A popup is for a short decision, not a multi-step form.

Standard page structure:

1. Persistent page title and optional concise supporting text.
2. One primary task or information group.
3. Clearly separated secondary actions.
4. Persistent, easy-to-find back navigation on detail/workflow pages.
5. Explicit loading, empty, validation-error, success and failure states.
6. Save/continue actions placed consistently and never hidden behind decorative content.

Long lists use lazy/paged rendering and retain search/filter state. Large forms are split into logical sections or dedicated steps. On smaller phones, controls wrap or stack rather than compressing into tiny columns.

## 5. Planned top-level navigation

The intended navigation hierarchy after route implementation is:

- Home
- Tournaments
- Players
- Reports
- More

`More` is a navigation hub only; it does not combine separate tools into one crowded screen. Calculator, Database, Activity and Settings remain their own pages. Existing Records and Results destinations will be mapped to the appropriate new areas without breaking old saved records.

## 6. Tournament route hierarchy

### Shared creation flow

`Tournaments → Create Tournament → Mode Selection → Format Selection → Tournament Setup → Slots / Teams → Matches → Results → Tournament Report / History`

Only the formats for the selected mode appear.

### BR

- Solo — preserve the existing 48-individual-slot workflow and scoring compatibility.
- Duo — dedicated team slots with two member slots per team.
- Squad — dedicated team slots with four member slots per team.
- BR uses its own elimination + kills + Booyah scoring strategy. Team placement versus individual placement for Duo/Squad remains a business-rule decision and must not be guessed during UI implementation.

### CS

- 1v1, 2v2, 3v3 and 4v4.
- Each format has two team rosters and a dedicated match/result workflow.
- CS does not use BR elimination-point logic.
- The confirmed user rule is that the team receiving Booyah wins; any multi-round tournament aggregation rule must be specified before implementing it.

### Lone Wolf

- 1v1 and 2v2.
- Dedicated team/member slots and separate result workflow.
- Winner/scoring details are not defined yet; do not copy BR or CS scoring by assumption.

## 7. Slot and team page standards

Team-based slot pages must not render every team/member as a giant unbounded form. Use lazy team lists, expandable team detail, member assignment search and clear empty/filled states. Keep team identity separate from player identity. Replacements must retain history and must never silently remove a player's historical data.

Slot assignment flow:

`Select team/slot → Search player → Preview identity → Assign → Confirmed slot state`

Duplicate player assignment, duplicate UID, incomplete team and invalid format capacity must be validated before match start. The screen should show assigned/required counts and identify missing members without forcing the user to inspect every team.

## 8. Popup policy

Use dialogs or bottom sheets only for short interactions:

- Confirm delete, archive, restore, replace or discard.
- Select one quick option.
- Resolve a small validation warning.
- Show a concise success or failure result.

Use a dedicated page for multi-field player entry, tournament setup, team editing, match data entry, result review, backup restore and report configuration. No important workflow should be buried in nested popups.

## 9. Settings standards

Keep only functional settings, grouped into dedicated pages:

1. Server Management — bundled server export, endpoint, connection test/status and sign-in/device controls.
2. Database & Backup — local database status, backup, restore and verification.
3. Appearance — theme, accent and text size only when each preference is implemented.
4. Report Preferences — default format, quality and destination where supported.
5. App Maintenance — storage, diagnostics and optional-feature management.
6. About — version and compatibility information.

Scoring rules should be accessible contextually from the relevant calculator/match workflow, not kept as an unnecessary general settings destination. Activity History remains its own top-level tool/page.

## 10. Optional-feature management and protected core

Optional user-added modules, custom presets and shortcuts may be enabled, disabled or deleted through a dedicated Feature Management page. Removing a module must not delete its historical tournament records. Core navigation, player identity, database, audit/security, historical records and scoring integrity are protected and cannot be removed by Feature Management.

## 11. Performance and responsive rules

- Use lazy lists for players, teams, slots, reports and history.
- Avoid loading all player/team rows when only a visible page is needed.
- Use indexed database queries for search and filtered history.
- Avoid unnecessary full-screen recomposition and repeated database reads.
- Keep report rendering, backup and restore work off the UI thread.
- Load only the selected mode's slot workflow.
- Keep forms and dialogs bounded to the screen and keyboard insets.
- Maintain usable touch targets and readable text on narrow/older devices.

## 12. Phase 2 boundaries

Implemented: design tokens, typography scale, reusable component primitives, Home screen adoption of shared primary-action/metric components, and the written UI/page architecture standard.

Not implemented in this phase: new routes, tournament mode models, team entities, slot generators, new scoring engines, Room migrations, redesigned reports, or APK build. These belong to later implementation phases and require their own tests.
