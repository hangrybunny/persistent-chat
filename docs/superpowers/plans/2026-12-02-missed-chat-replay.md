# Missed Chat Replay Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replay public chat and public system announcements missed between sessions to returning Fabric server players, without client installation.

**Architecture:** Replace server capture and custom-payload emission with a public-only history and a persisted disconnect sequence per offline UUID. Deliver qualifying text entirely through vanilla system or sender-attributed player chat messages after join, independent of the optional client mod.

**Tech Stack:** Java 25, Fabric, Minecraft 26.3, Gradle/Stonecutter, NBT or bounded file persistence.

**Spec:** `docs/superpowers/specs/2026-12-02-missed-chat-replay-design.md`

## Global Constraints

- Fabric Minecraft 26.3, offline mode, no authentication; offline UUID is not proof of identity.
- Maximum 30 eligible messages total (chat and system combined), oldest first, `[Lịch sử]` prefix, first-time joins and empty results silent.
- No legacy buffer reads, custom-payload sends, nonpublic or overlay messages, or production deployment.
- Retain optional client local history; do not add any runtime dependency.

## Review Focus

1. Styled Chat routing changes must not turn a restricted message into public history (Task 2).
2. Recipient visibility/filtering must not be bypassed by switching to vanilla system packets (Task 2).
3. A disconnect followed by a restart must not lose its cutoff (Task 1).
4. Damaged new state must not replay legacy data or expand the replay audience (Task 1).
5. A vanilla reconnect with no intervening public chat must remain silent (Tasks 1 and 2).

### Task 1: Persist a bounded replay window and per-player cutoffs

**Files:** Create `src/main/java/dev/liqw/persistentchat/utils/MissedChatHistory.java` and `src/test/java/dev/liqw/persistentchat/utils/MissedChatHistoryTest.java`; modify `build.gradle.kts` to wire the selected test runner if needed.

**Interfaces:** `MissedChatHistory.open(Path file)`, `void append(String text, UUID excludedPlayer)` (null for ordinary entries; otherwise identifies a player who must not receive their own join/leave notice), `void disconnected(UUID player)`, and `List<String> consumeMissed(UUID player)` (persist removal of the cutoff before returning anything); surface persistence I/O errors explicitly. Use server-thread ownership.

- [ ] Write tests for unknown UUID → empty, disconnect then no new text → empty, two disconnect cutoffs → different suffixes, 35 missed public chat/system lines combined → exactly messages 6–35, player’s own join/leave entry → excluded only for that player, equal text twice → both present, disconnect then reopen before consume → same suffix and continued sequence, consume then reopen without disconnect → no stale replay, corrupt state → safe failure/no replay. Seed a sibling `message-buffer.dat` and confirm it is ignored.
- [ ] Run `bash ./gradlew :26.3:test --tests '*MissedChatHistoryTest'` and confirm the missing implementation fails.
- [ ] Implement a new file format with a monotonic sequence and persisted UUID cutoffs; replace snapshots atomically and validate decoded state before use. Do not touch `message-buffer.dat`.
- [ ] Rerun the targeted tests and confirm they pass.

### Task 2: Integrate Fabric events and vanilla delivery

**Files:** Modify `PersistentChat.java` and `mixin/PlayerListMixin.java` under `src/main/java/dev/liqw/persistentchat/`; document install/verification in `README.md`. Reuse existing lifecycle hooks and clean up server-only legacy types/config if unused; leave client local persistence unchanged.

**Interfaces:** Call `MissedChatHistory` from the server thread, on start, qualifying global public chat and verified server-wide non-overlay announcements, player disconnect and join. Join uses vanilla per-recipient packets with `[Lịch sử]`: non-overlay system packets for announcements and unsigned player-chat packets with the original sender UUID for player chat, and never calls `sender.sendPacket` with the old payload.

- [ ] Trace actual global chat and Styled Chat hooks for 26.3 and identify a capture point with a verifiable public audience. Reject unknown routes instead of assuming all calls to `broadcastChatMessage` are public. Verify announcement routes separately and retain the subject UUID for join/leave notices. Verify disconnect delivery during server shutdown and read 26.3 APIs for recipient chat visibility and filtering. If the public route cannot be verified with Styled Chat, leave capture disabled for it and report the limitation.
- [ ] Define integration cases before wiring: A leaves, public line sent, only A receives it on vanilla join; first join/same-name immediate reconnect has no replay; public system announcements appear in chronological order with chat; staff-only alerts, private command responses, whispers, team chat, overlays, the recipient’s own join/leave and replay output stay absent; a restricted/filtered recipient is not given raw text; repeat across shut down and restart with Styled Chat and Fabric API installed.
- [ ] Wire the lifecycle and public-text capture; strip interactive content, filter by recipient policy, and stop the old payload sender entirely. Persist cutoffs at disconnect on clean shutdown before state disposal. Warn and fail closed on unreadable replay state.
- [ ] Run `bash ./gradlew --no-configuration-cache --configure-on-demand :26.3:test :26.3:buildAndCollect`. Check the non-sources JAR exists in `build/libs/2.0.1/`, verify behavior on an isolated 26.3 test world, and document any cases that could not be exercised.
- [ ] Request a read-only final review; do not commit or deploy without authorization.
