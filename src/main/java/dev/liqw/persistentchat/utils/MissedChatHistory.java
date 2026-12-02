package dev.liqw.persistentchat.utils;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class MissedChatHistory {
    private static final int V2_FORMAT = 0x50434802;
    private static final int V3_FORMAT = 0x50434803;
    private static final int FORMAT = 0x50434804;
    private static final int MAX_LINES = 30;

    private final Path file;
    private final ArrayDeque<Line> entries = new ArrayDeque<>();

    public record Author(UUID id, String name) {}
    /** {@code recordedAt} is epoch milliseconds, or null for lines saved before timestamps existed. */
    public record Line(String text, Author author, Long recordedAt) {}

    private MissedChatHistory(Path file) {
        this.file = file.toAbsolutePath();
    }

    public static MissedChatHistory open(Path file) throws IOException {
        var history = new MissedChatHistory(file);
        DataInputStream input;
        try {
            input = new DataInputStream(new BufferedInputStream(Files.newInputStream(file)));
        } catch (NoSuchFileException e) {
            return history;
        }
        try (input) {
            int format = input.readInt();
            if (format != FORMAT && format != V3_FORMAT && format != V2_FORMAT) {
                throw new IOException("Unknown missed chat format");
            }
            long previousSequence = 0;
            if (format == V2_FORMAT) {
                input.readBoolean(); // Old session marker.
                previousSequence = input.readLong();
            }
            int count = input.readInt();
            if (count < 0 || count > MAX_LINES ||
                    (format == V2_FORMAT && count != Math.min(previousSequence, MAX_LINES))) {
                throw new IOException("Invalid missed chat window");
            }
            for (int i = 0; i < count; i++) {
                String text = input.readUTF();
                Long recordedAt = null;
                if (format == FORMAT) {
                    long stored = input.readLong();
                    recordedAt = stored == 0L ? null : stored;
                } else if (input.readBoolean()) {
                    readUuid(input); // Old own-join/leave exclusion; those notices are now shown to everyone.
                }
                Author author = input.readBoolean() ? new Author(readUuid(input), input.readUTF()) : null;
                history.entries.addLast(new Line(text, author, recordedAt));
            }
            if (format == V2_FORMAT) {
                int cutoffCount = input.readInt();
                if (cutoffCount < 0) throw new IOException("Invalid missed chat cutoff count");
                input.skipNBytes(24L * cutoffCount); // UUID plus sequence per old cutoff.
            }
            if (input.read() != -1) throw new IOException("Unexpected missed chat data");
        }
        return history;
    }

    public void appendSystem(String text, long recordedAt) throws IOException {
        append(new Line(text, null, recordedAt));
    }

    public void appendPlayer(String text, Author author, long recordedAt) throws IOException {
        append(new Line(text, Objects.requireNonNull(author), recordedAt));
    }

    private void append(Line line) throws IOException {
        entries.addLast(line);
        Line evicted = entries.size() > MAX_LINES ? entries.removeFirst() : null;
        try {
            save();
        } catch (IOException e) {
            entries.removeLast();
            if (evicted != null) entries.addFirst(evicted);
            throw e;
        }
    }

    public List<Line> latestLines(boolean includePlayerChat) {
        return entries.stream()
                .filter(line -> includePlayerChat || line.author() == null)
                .toList();
    }

    private void save() throws IOException {
        Files.createDirectories(file.getParent());
        Path temp = Files.createTempFile(file.getParent(), "missed-chat-", ".tmp");
        try {
            try (var output = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(temp)))) {
                output.writeInt(FORMAT);
                output.writeInt(entries.size());
                for (Line line : entries) {
                    output.writeUTF(line.text());
                    // Lines migrated from older files have no time; 0 is never a real record time here.
                    output.writeLong(line.recordedAt() == null ? 0L : line.recordedAt());
                    output.writeBoolean(line.author() != null);
                    if (line.author() != null) {
                        writeUuid(output, line.author().id());
                        output.writeUTF(line.author().name());
                    }
                }
            }
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static UUID readUuid(DataInputStream input) throws IOException {
        return new UUID(input.readLong(), input.readLong());
    }

    private static void writeUuid(DataOutputStream output, UUID uuid) throws IOException {
        output.writeLong(uuid.getMostSignificantBits());
        output.writeLong(uuid.getLeastSignificantBits());
    }
}
