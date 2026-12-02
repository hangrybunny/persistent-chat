package dev.liqw.persistentchat.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReplayPrefixTest {
    // 2025-12-03T00:00:00Z is 07:00:00 on 03/12 in GMT+7.
    private static final long MORNING = 1764720000000L;
    // 2025-12-02T17:30:15Z is 00:30:15 on 03/12 in GMT+7.
    private static final long AFTER_MIDNIGHT = 1764696615000L;

    @Test
    void addsDateAndTimeWhenLineHasNoTime() {
        assertEquals("[Lịch sử 03/12 07:00:00] Binh joined the game",
                ReplayPrefix.format("Binh joined the game", MORNING));
    }

    @Test
    void usesGmtPlus7DateAfterUtcEvening() {
        assertEquals("[Lịch sử 03/12 00:30:15] news", ReplayPrefix.format("news", AFTER_MIDNIGHT));
    }

    @Test
    void addsOnlyDateWhenStyledChatAlreadyShowsTime() {
        assertEquals("[Lịch sử 03/12] [07:00:00] <Binh> hi",
                ReplayPrefix.format("[07:00:00] <Binh> hi", MORNING));
    }

    @Test
    void keepsFullPrefixWhenBracketIsNotATime() {
        assertEquals("[Lịch sử 03/12 07:00:00] [Server] hello",
                ReplayPrefix.format("[Server] hello", MORNING));
    }

    @Test
    void omitsTimeForLinesRecordedBeforeTimestamps() {
        assertEquals("[Lịch sử] old line", ReplayPrefix.format("old line", null));
    }
}
