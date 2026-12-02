# Replay timestamps and own join/leave notices

Extends the latest-chat-on-join behavior (Fabric Minecraft 26.3, no client mod).

- Each replayed line is prefixed `[Lịch sử dd/MM HH:mm:ss]` in fixed GMT+7 (`UTC+07:00`, no DST), using the server time at which the line was recorded. Live chat is unchanged.
- Lines stored before this change have no recorded time and are shown as `[Lịch sử] ...`; no time is guessed.
- Join/leave notices are replayed to everyone, including the player they concern. The join notice for the join currently in progress is not replayed to that player, because vanilla already shows it live (the snapshot is taken before that broadcast).
- Unchanged: shared 30-line window, oldest first, public-only capture, chat visibility/text-filter rules, sender UUID attribution, `message-buffer.dat` never imported.

## Approaches

Store a per-line epoch-millisecond timestamp (store format v4) and format it at replay time. Rejected: baking the formatted time into the stored text (cannot change format or zone later, and mixes display with data). Rejected: approximating missing times for old lines (would show false times). v2/v3 files load with no timestamps and are upgraded atomically on the next recorded line. Drop the per-line exclusion field; it only existed to hide a player's own join/leave.
