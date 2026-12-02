# Replay Timestamps Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show the GMT+7 record time on each replayed line and replay players' own join/leave notices.

**Architecture:** Record `System.currentTimeMillis()` with each entry in a v4 store; format at replay in `VanillaReplay`. Remove per-line exclusion.

**Tech Stack:** Java, Fabric, Stonecutter, JUnit, Minecraft 26.3.

**Spec:** `docs/superpowers/specs/2026-12-02-replay-timestamps-design.md`

## Global Constraints

- Prefix exactly `[Lịch sử dd/MM HH:mm:ss] ` in `UTC+07:00`; untimed old lines use `[Lịch sử] `.
- 30 lines, oldest first; read-only replay; no commit or deployment.

## Review Focus

- v2 and v3 files still load (no timestamps), and upgrade on the next append.
- A timestamp near midnight UTC renders on the next GMT+7 day.
- The joining player's own current join is not duplicated; their earlier join/leave lines are shown.

### Task 1: Timestamped store and replay prefix

**Files:** `utils/MissedChatHistory.java`, `utils/VanillaReplay.java`, `PersistentChat.java`, `mixin/PlayerListMixin.java`, `mixin/ServerChatMixin.java`, `MissedChatHistoryTest.java`, `README.md`.

**Interfaces:** `appendSystem(String text, long recordedAt)`, `appendPlayer(String text, Author author, long recordedAt)`, `latestLines(boolean includePlayerChat)`; `Line(String text, Author author, Long recordedAt)`; `VanillaReplay.prefix(Long recordedAt) -> String`.

- [ ] Tests: own join/leave lines present; v4 timestamp round-trip; v3 and v2 fixtures load with null times; `prefix(1764720000000L)` is `[Lịch sử 03/12 07:00:00] ` and `prefix(null)` is `[Lịch sử] `. Watch them fail.
- [ ] Implement; remove `broadcastPresence`/exclusion; keep the pre-broadcast snapshot.
- [ ] Build all four targets; isolated 26.3 server: verify timestamps and own join/leave; request review.
