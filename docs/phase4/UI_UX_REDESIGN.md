# Phase 4 — UI / UX Redesign

## Scope

This phase refreshes the offline Android application's screens and navigation. It does not add server connectivity, change the local database schema version, or alter the scoring formula.

## Updated screens

- Home: clearer primary action, consistent record progress cards, and readable overview tiles.
- Records: search by record name or ID; filter All, In Progress, and Complete; visible 48-player statistics progress; create-record shortcut.
- Players: less crowded filter/action layout, readable player cards, and a dedicated profile navigation action.
- Player Profile (new): local identity information, masked phone number with explicit copy/reveal actions, lifetime aggregate statistics, and record-by-record performance history. On Android 13+ clipboard content is marked sensitive; older Android releases do not guarantee clipboard preview protection.
- Results: searchable lifetime leaderboard while preserving each player's original rank in the full list.
- Settings and Local Storage: consistent dark theme, clearer offline status, and corrected displayed app version.
- Record editor, review, match statistics, ranking, scoring rules, result preview, activity, backup and restore: common readable typography and spacing adjustments.

## Navigation fixes

System Back now follows the record workflow: editor → records, review → editor, statistics → review, ranking → results, final report → ranking, and profile → player database. Secondary settings pages return to Settings.

## Visual system

- Palette remains AMOLED black, crimson red, metallic gold, white, and muted gray.
- Body text below 11sp was removed from the Compose screen layer; compact metadata now uses a minimum 11sp.
- Small body line heights were increased to improve readability.
- Existing user-supplied ZFQ logo assets and app icon resources were preserved.

## Data / schema impact

- Room schema stays at version 7; no migration is needed.
- Added read-only Room observations for a player's profile and record history.
- Added no network requests, INTERNET permission, or cloud worker initialization.

## Validation

- Source-level Kotlin parser scan: no parser/syntax diagnostics in the changed Kotlin files.
- Room profile-history SQL was executed against a matching SQLite test schema.
- Manifest/resource XML parsed successfully.
- ZIP integrity checked after packaging.
- Full Gradle/KSP build was attempted but could not start: the Gradle 9.8.2 distribution was not present locally and `services.gradle.org` could not be resolved from this environment. Therefore no APK build or device UI test is claimed.


## Final stabilization pass — Android 15+ and typography

- The Activity now uses edge-to-edge window layout and explicit dark system-bar icon styling.
- Custom (non-Scaffold) destinations apply safe-drawing and IME padding at the destination host. The four Material 3 Scaffold destinations use Scaffold's own content insets, avoiding duplicate padding.
- The 48-slot, player-entry and statistics flows remain unchanged; a new-player-in-slot dialog now restores its typed fields after Activity recreation.
- Compact labels and status text were raised to a minimum 11sp to match the UI readability rule.
- This source-side repair is statically checked; Android 15/16 physical-device visual verification remains pending.
