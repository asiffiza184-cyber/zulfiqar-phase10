# Phase 7 — Lone Wolf Tournament System

**Application:** ZULFIQAR E SPORTS  
**Android release identity:** `0.31.0-major-scoring` / `versionCode 31`  
**Room schema:** `12` (unchanged)  
**Formats:** `1V1`, `2V2`

## Scope implemented

- Lone Wolf is available as a distinct tournament mode alongside BR and CS.
- Format selection exposes only 1v1 and 2v2.
- Each tournament creates exactly two teams:
  - 1v1: one player per team, two player slots total.
  - 2v2: two players per team, four player slots total.
- Existing player registry, UID uniqueness checks, slot assignment, replacement history, audit events, and grouped/lazy team-slot editor are reused.
- Separate Lone Wolf match-result and team-ranking screens are routed from the tournament workflow.
- Winner and runner-up are saved as team placements `1` and `2`; no BR placement points, kill points, or CS Booyah flag is written.
- Finalization requires both complete rosters, valid unique player identities/UIDs, exactly two team records, valid placements, and no Booyah flag.
- PNG/PDF exports identify the event as LONE WOLF and label the result as an admin-selected winner.
- Backup/restore validates Lone Wolf's exact two-team slot layout and either pending results or placements `1` and `2`.
- Home, record list and results summary show mode-specific capacities and winner status.

## Winner-rule boundary

The user specified Lone Wolf formats (1v1 and 2v2) but did not provide a scoring or winner-selection rule. This implementation therefore uses a **provisional admin-selected winner** flow. It does not infer that Booyah, round count, or BR points decide Lone Wolf. If a different official rule is later supplied, the winner workflow can be replaced without changing the player-slot model.

## Data and synchronization

- Existing Room schema 12 already contains team and team-member slot columns; no schema migration is required.
- Existing BR Solo, BR Duo/Squad and CS records are not recalculated or rewritten.
- Lone Wolf remains local-only. The bundled Server's current record contract is BR Solo/player-registry oriented; sending Lone Wolf outcomes would lose team-winner semantics, so remote record sync remains blocked.
- Encrypted portable backup/restore is the supported recovery/transfer path for Lone Wolf records.

## Navigation

`Create Tournament → Lone Wolf → 1v1 / 2v2 → Team Slots → Match Result → Team Results → Final Report`

The mode has separate result/ranking screens; shared reusable slot picker, database entities, and two-team report layout avoid unnecessary duplicated logic.
