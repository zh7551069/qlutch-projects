---
title: "Social currency architecture spine"
template: arch-spine
label: "Architecture Spine"
version: 1.0.0
category: delivery
description: "Shared boundaries for the Qlutch economy: one ledger, one wallet, and the product rules settled on 2026-12-18."
status: active
created: 2026-12-18
updated: 2026-12-18
---

# Social currency architecture spine

## Table of Contents

- [Context and inherited invariants](#context-and-inherited-invariants)
- [Design paradigm and boundaries](#design-paradigm-and-boundaries)
- [AI and probabilistic boundaries](#ai-and-probabilistic-boundaries)
- [Invariants and decisions](#invariants-and-decisions)
- [Consistency conventions](#consistency-conventions)
- [Stack](#stack)
- [Contract index](#contract-index)
- [Capability map](#capability-map)
- [Explicitly deferred decisions](#explicitly-deferred-decisions)
- [Open questions](#open-questions)

## Context and inherited invariants

Local authority plan (do not copy it into this spine): `/Users/zenghui/Documents/code/qlutch/v1.0.0/架构/B 方案 · Gizmo 社交货币与整体架构（v0.1.0 · 2026-12-18）.md`.

Product change note v0.1.2 (2026-12-18, 帮助中心正文优先) supersedes that plan's open conflict list. Settled items below are adopted. The plan's §8 items that the change note closed are not open questions. Numbers the change note does not settle stay out of `packages/contracts/openapi.yaml`.

No parent `arch-enterprise`. Brownfield conventions ratified from `origin/main` `e64f02a1d3e0e155d8f7cc88c563b7ba0112fb2b`: one API, economy code in `services/api/internal/knowledge/`, wallet `knowledge_economy_wallets`, ledger `knowledge_economy_ledger` unique on `(user_id, source, dedupe_key)`.

Platforms for this spine: Android and iOS.

## Design paradigm and boundaries

Modular monolith. Clients call the HTTP API through generated contract clients. Balances change only inside the API, through `applyLedger` and a commit that writes the ledger row, the wallet, and the related session together.

```mermaid
flowchart LR
  Android --> API[services/api]
  iOS --> API
  API --> PG[(PostgreSQL)]
  API --> AI[services/airuntime]
```

Core ownership: the economy wallet owns account balances. A practice session owns combo, yellow hearts, and the blue-continuation flag for that round. The wallet also records whether red-heart regen is paused while blue hearts are in control, so a read outside that session cannot refill early.

## AI and probabilistic boundaries

Model calls stay on `services/airuntime` `Call`, `RunS01`, or `RunS02`. Import and practice generation may be probabilistic. XP, coins, hearts, and inventory commits stay deterministic in the API. A model response must not write a balance.

## Invariants and decisions

### AD-1 — Server ledger is the only balance writer

- **Binds:** all
- **Prevents:** a client, a home aggregate, or a second wallet changing coins or hearts on its own
- **Rule:** Account balances change only when the API appends an economy ledger entry and commits the wallet in the same write. Clients display the server snapshot.
- **Why:** The home aggregate's coin field is not the economy wallet. [ADOPTED]

### AD-2 — Ledger entries are idempotent

- **Binds:** all
- **Prevents:** a retried answer, gift, or grant applying twice
- **Rule:** Every balance change is one ledger entry, unique on `(user_id, source, dedupe_key)`. A repeat of that key returns without applying the delta again. [ADOPTED]

### AD-3 — Ledger, wallet, and session commit together

- **Binds:** all
- **Prevents:** a ledger row without the wallet, or a saved session whose rewards were dropped
- **Rule:** The ledger entry, the wallet, and the practice session touched by that change commit in one transaction. A ledger error fails the request. Concurrent wallet writes use a row version so a stale snapshot cannot overwrite a newer one. [ADOPTED]

### AD-4 — One economy wallet for coins

- **Binds:** all
- **Prevents:** chat gifts, practice rewards, and later shop spends reading different coin balances
- **Rule:** Quiz rewards, shop spends, skips, chat gifts, and invite grants all read and change `knowledge_economy_wallets`. New capabilities add a source code, an asset type, or domain state. They do not add a wallet. [ADOPTED]

### AD-5 — Entitlements are server judgments

- **Binds:** all
- **Prevents:** a client receipt or a shop stub unlocking unlimited hearts
- **Rule:** A subscription changes exemption checks only after the API validates the store receipt. Unlimited means unlimited red hearts and does not require Super Hearts. Until that entitlement exists, do not invent a client-side unlimited flag. [ADOPTED]

### AD-6 — Unsettled numbers are not contract constants

- **Binds:** all
- **Prevents:** an open conflict or an unspecified threshold landing in `openapi.yaml`
- **Rule:** A number becomes a contract constant only after a versioned change note settles it and the owning epic's contract is updated. Code may use a settled number for behavior that already exists. Do not add OpenAPI fields or error codes for a surface that is not built. [ADOPTED]

### AD-7 — Combo ladder multiplies XP only

- **Binds:** practice
- **Prevents:** keeping 2-combo 1.5x and 3-combo 2x, and multiplying first-correct coins
- **Rule:** Unaided correct answers use the research ladder: 3 → 1.5x, 5 → 2x, 10 → 2.5x, 15 → 3x, 20 → 3.5x, 25 → 4x, 30 → 4.5x, 35 and above → 5x. Hint or reveal breaks the combo. Coins are not multiplied. This replaces the candidate that said to keep the 2/3 combo until a later decision. [ADOPTED]

### AD-8 — Super Hearts continue after red hearts hit zero

- **Binds:** practice
- **Prevents:** a wrong answer spending a red heart while Super Hearts "protect" it, and a purchase after exhaustion rescuing the current run
- **Rule:** Super Hearts are extra lives that take over only after red hearts are already zero, and only if they were in inventory before that. The wrong answer that hits zero does not itself spend a Super Heart. Buying after red hearts are zero does not apply until red hearts have refilled. While Super Hearts are in control, red hearts stay at 0 and the 10-minute natural regen does not run and does not report a regen time. When the last Super Heart is spent, regen starts from 0; time spent paused is not converted into hearts. [ADOPTED]

### AD-9 — Free hearts

- **Binds:** practice
- **Prevents:** treating the subscription screenshot's 15 as the daily cap
- **Rule:** 10 red hearts per day, 15 on the signup day. Regen interval stays 10 minutes outside AD-8's pause. [ADOPTED]

### AD-10 — Settled shop, invite, import, folder, and streak rules

- **Binds:** the epic that builds each surface
- **Prevents:** implementing the older conflicting number when that surface is built
- **Rule:** These are settled and are not open conflicts. They are not OpenAPI constants until that surface's contract exists.
  - Super Hearts price, if a price is stored: 5 for 500 coins, 10 for 900, 25 for 2000.
  - Invite reward: 1,000 coins per friend who joins by link or QR. Do not also grant 10 Super Hearts.
  - School leaderboard unlocks after at least one invite.
  - Folders are decks and subdecks.
  - Free Magic Import: 2 per day and 20 minutes between imports. Unlimited removes the wait.
  - Streak target is the daily question-count ladder (2, 10, 20, 30, 40, 50, 75, 125, 250) plus Streak Freeze and Streak Repair, not a check-in that counts a day on the first correct answer. [ADOPTED]

## Consistency conventions

| Concern | Convention |
|---|---|
| Balance mutation | `applyLedger` then one commit of ledger, wallet, and session |
| Idempotency | `(user_id, source, dedupe_key)` |
| Wallet concurrency | `version` on the wallet payload, compared under a row lock |
| Dates | Practice day is UTC `YYYY-MM-DD` |
| Contracts | `docs/contracts/` prose and `packages/contracts/openapi.yaml`; generated clients are not hand-edited |
| Platforms | Android and iOS. Do not start Harmony work from this spine |

## Stack

Ratified from `AGENTS.md`, not re-selected here: Go 1.27.4, Node >= 26.13.1, pnpm 12.21.0, PostgreSQL, Redis, object storage, `services/airuntime` for models.

## Contract index

| Contract | Status | Owning epic | Canonical path |
|---|---|---|---|
| Contract index | active | shared | `docs/contracts/README.md` |
| Machine-readable source | active | shared | `packages/contracts/openapi.yaml` |
| Practice rebuild | active, pause sentence not yet amended | practice | `docs/contracts/C 契约 · 重新开发刷题页并删除老版本（v0.1.2-C · 2026-12-12）.md` |

Do not copy endpoint payloads into this spine. AD-8's pause is implemented on existing fields (`focus_remaining` stays 0, `focus_next_regen_at` is null while paused). The practice contract still says null means the cap is full. Amending that sentence belongs to a later contract revision, not to a new field invented here.

## Capability map

| Capability | Location | Governing decisions |
|---|---|---|
| Ledger, wallet, practice rewards | `services/api/internal/knowledge/` | AD-1–AD-4, AD-7–AD-9 |
| Chat gifts | `services/api/internal/engage/chat.go` | AD-1, AD-4 |
| Shop, invite rewards, school leaderboard, folders, Magic Import quota, Streak Freeze and Repair | not built | AD-6, AD-10 |

## Explicitly deferred decisions

- Shop, invite grant, school-leaderboard unlock, deck folders, and Magic Import quota wait until those surfaces exist. AD-10 is the rule for that work. Do not add the routes or contract fields in advance.
- Streak Freeze and Streak Repair wait for inventory and a repair surface. The existing streak day count now advances when the day's correct-answer count first reaches 2, and the higher tiers are stored on the wallet. They are not new API fields.
- Unlimited red hearts wait for a validated subscription entitlement (AD-5).
- Whether to split an `economy` package out of `knowledge` waits for a later epic.
- Amending the practice contract's `focus_next_regen_at` null wording waits for a contract revision.

## Open questions

- Anti-cheat thresholds, payment channel, and collection drop rules are unset. Do not encode them.
- XP that can be spent (Live bets) still conflicts with XP that only increases. Unset. Do not pick a side here.
