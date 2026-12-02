# Latest Chat on Join Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Send the current public history window on every join instead of tracking per-player absence.

**Architecture:** Keep the existing 30-entry queue and audience rules, but make replay a read-only lookup. Accept version 2 snapshots and write a simpler version 3 atomically on append.

**Tech Stack:** Java, Fabric, Stonecutter, JUnit, Minecraft 26.3.

**Spec:** `docs/superpowers/specs/2026-12-02-latest-chat-on-join-design.md`

## Global Constraints

- Limit is 30 lines total, oldest first, `[Lịch sử]`; no client installation or production deployment.
- Preserve existing eligibility and sender attribution; never import `message-buffer.dat`.
- No per-player disconnect cutoff or old-mode toggle.

## Review Focus

- Repeated or first-time joins see the same matching window, without mutating disk.
- A v2 snapshot, including one marked unclean, preserves lines and audience exclusions while ignoring cutoffs.
- Truncated snapshots still fail closed; normal v3 snapshots survive reopen.
- Own join notice must neither appear nor prematurely evict the thirtieth older line from the joining player's snapshot.
- System-only recipients do not get player-authored replay.

### Task 1: Store and integrate read-only replay

**Files:** `src/main/java/dev/liqw/persistentchat/utils/MissedChatHistory.java`, `src/main/java/dev/liqw/persistentchat/PersistentChat.java`, `src/main/java/dev/liqw/persistentchat/mixin/PlayerListMixin.java`, `src/test/java/dev/liqw/persistentchat/utils/MissedChatHistoryTest.java`, `README.md`.

**Interfaces:** `MissedChatHistory.open(Path)` loads v2 or v3; `List<Line> latestLines(UUID player, boolean includePlayerChat)` is read-only. Keep `appendPlayer` and `appendSystem` unchanged. At the `placeNewPlayer` broadcast, take the replay snapshot before recording the join notice; send the snapshot at method return. Record the notice at its normal point for future joins with its existing exclusion UUID.

- [ ] Write tests: first-time lookup and repeated lookup return the same lines with unchanged file bytes; 35 mixed lines return 6–35; own presence and disallowed player chat are excluded; a binary v2 fixture with an open session and a cutoff loads and survives append/reopen; corrupt state and legacy filename handling stay covered.
- [ ] Run `bash ./gradlew --no-configuration-cache --configure-on-demand :26.3:test` and observe failure for missing read-only API.
- [ ] Implement the store without sequence/cutoffs and wire the server join/disconnect changes. Preserve existing packet types and privacy decisions. Update README.
- [ ] Run `bash ./gradlew --no-configuration-cache --configure-on-demand :26.3:buildAndCollect :26.1:build :1.21.11:build :1.21.1:build` and verify tests and the 26.3 JAR. On isolated 26.3 with Styled Chat, smoke-test first join, repeated join and preservation across restart. Request read-only review; do not commit or deploy.
