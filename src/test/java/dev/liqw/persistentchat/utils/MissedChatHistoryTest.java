package dev.liqw.persistentchat.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class MissedChatHistoryTest {
    private static final UUID BINH = new UUID(0, 2);
    private static final long T = 1764720000000L; // 2025-12-03T00:00:00Z

    @TempDir Path world;

    @Test
    void replaysSharedHistoryOnFirstAndRepeatedJoin() throws IOException {
        Files.writeString(world.resolve("message-buffer.dat"), "not imported");
        var history = open();
        history.appendSystem("public", T);
        byte[] before = Files.readAllBytes(world.resolve("missed-chat.dat"));
        assertEquals(List.of("public"), texts(history, true));
        assertEquals(List.of("public"), texts(history, true));
        assertArrayEquals(before, Files.readAllBytes(world.resolve("missed-chat.dat")));
        assertEquals("not imported", Files.readString(world.resolve("message-buffer.dat")));
    }

    @Test
    void retainsOnlyLatestThirtyInOrder() throws IOException {
        var history = open();
        for (int i = 1; i <= 35; i++) {
            if (i % 2 == 0) history.appendPlayer("line " + i, new MissedChatHistory.Author(BINH, "Binh"), T + i);
            else history.appendSystem("line " + i, T + i);
        }
        assertEquals(IntStream.rangeClosed(6, 35).mapToObj(i -> "line " + i).toList(), texts(open(), true));
    }

    @Test
    void keepsJoinAndLeaveNoticesForEveryone() throws IOException {
        var history = open();
        history.appendSystem("An joined the game", T);
        history.appendSystem("An left the game", T + 1);
        assertEquals(List.of("An joined the game", "An left the game"), texts(open(), true));
    }

    @Test
    void systemOnlyHistoryPreservesAnnouncementsWithoutPlayerChat() throws IOException {
        var history = open();
        history.appendPlayer("player chat", new MissedChatHistory.Author(BINH, "Binh"), T);
        history.appendSystem("server announcement", T + 1);
        assertEquals(List.of("server announcement"), texts(open(), false));
        assertEquals(List.of("player chat", "server announcement"), texts(open(), true));
    }

    @Test
    void persistsAuthorAndRecordTime() throws IOException {
        var history = open();
        var author = new MissedChatHistory.Author(BINH, "Binh");
        history.appendPlayer("hello", author, T);
        history.appendSystem("news", T + 1000);
        assertEquals(List.of(new MissedChatHistory.Line("hello", author, T),
                        new MissedChatHistory.Line("news", null, T + 1000)),
                open().latestLines(true));
    }

    @Test
    void loadsVersionThreeWithoutTimes() throws IOException {
        Path file = world.resolve("missed-chat.dat");
        try (var output = new DataOutputStream(Files.newOutputStream(file))) {
            output.writeInt(0x50434803);
            output.writeInt(2);
            output.writeUTF("v3 line");
            output.writeBoolean(false);
            output.writeBoolean(false);
            output.writeUTF("Binh: hi");
            output.writeBoolean(true); // old exclusion, now ignored
            output.writeLong(0);
            output.writeLong(1);
            output.writeBoolean(true);
            output.writeLong(0);
            output.writeLong(2);
            output.writeUTF("Binh");
        }
        var history = open();
        assertEquals(List.of(new MissedChatHistory.Line("v3 line", null, null),
                        new MissedChatHistory.Line("Binh: hi", new MissedChatHistory.Author(BINH, "Binh"), null)),
                history.latestLines(true));
        history.appendSystem("new", T);
        assertEquals(java.util.Arrays.asList(null, null, T),
                open().latestLines(true).stream().map(MissedChatHistory.Line::recordedAt).toList());
    }

    @Test
    void keepsVersionTwoLinesAndIgnoresOldCutoffs() throws IOException {
        Path file = world.resolve("missed-chat.dat");
        try (var output = new DataOutputStream(Files.newOutputStream(file))) {
            output.writeInt(0x50434802);
            output.writeBoolean(true);
            output.writeLong(2);
            output.writeInt(2);
            output.writeUTF("older public line");
            output.writeBoolean(false); // no exclusion
            output.writeBoolean(false); // no author
            output.writeUTF("An left");
            output.writeBoolean(true);
            output.writeLong(0);
            output.writeLong(1);
            output.writeBoolean(false);
            output.writeInt(1);
            output.writeLong(0);
            output.writeLong(1);
            output.writeLong(2); // old cutoff was after both lines
        }
        byte[] before = Files.readAllBytes(file);
        var history = open();
        assertEquals(List.of("older public line", "An left"), texts(history, true));
        assertArrayEquals(before, Files.readAllBytes(file));
        history.appendSystem("new public line", T);
        assertEquals(List.of("older public line", "An left", "new public line"), texts(open(), true));
    }

    @Test
    void refusesTruncatedState() throws IOException {
        var history = open();
        history.appendSystem("message", T);
        Path file = world.resolve("missed-chat.dat");
        byte[] bytes = Files.readAllBytes(file);
        Files.write(file, java.util.Arrays.copyOf(bytes, bytes.length - 1));
        assertThrows(IOException.class, this::open);
    }

    private static List<String> texts(MissedChatHistory history, boolean includePlayerChat) {
        return history.latestLines(includePlayerChat).stream().map(MissedChatHistory.Line::text).toList();
    }

    private MissedChatHistory open() throws IOException {
        return MissedChatHistory.open(world.resolve("missed-chat.dat"));
    }
}
