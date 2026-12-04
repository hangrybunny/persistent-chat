package dev.liqw.persistentchat.utils;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NameColorTest {
    @Test
    void hashIsStandardFnv1a32() {
        // Published FNV-1a 32-bit test vectors.
        assertEquals(0x811C9DC5, NameColor.hash(""));
        assertEquals(0xE40C292C, NameColor.hash("a"));
        assertEquals(0xBF9CF968, NameColor.hash("foobar"));
    }

    @Test
    void pinnedColorsNeverChange() {
        // Changing these recolors existing players; only update them deliberately.
        assertEquals(0xE879F9, NameColor.of("Notch"));
        assertEquals(0xA3E635, NameColor.of("Binh"));
        assertEquals(0xE2C799, NameColor.of("jeb_"));
    }

    @Test
    void isDeterministicAndCaseSensitive() {
        assertEquals(NameColor.of("Steve"), NameColor.of(new String("Steve")));
        assertNotEquals(NameColor.of("Notch"), NameColor.of("notch"));
    }

    @Test
    void paletteEntriesAreDistinctBrightRgbColors() {
        Set<Integer> seen = new HashSet<>();
        for (int color : NameColor.PALETTE) {
            assertTrue(color >= 0 && color <= 0xFFFFFF, Integer.toHexString(color));
            assertTrue(seen.add(color), "duplicate " + Integer.toHexString(color));
            int r = color >> 16 & 0xFF, g = color >> 8 & 0xFF, b = color & 0xFF;
            // Readable on the dark chat background.
            assertTrue(0.2126 * r + 0.7152 * g + 0.0722 * b >= 110, "too dark " + Integer.toHexString(color));
            // Not gray-ish.
            assertTrue(Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) >= 60, "too gray " + Integer.toHexString(color));
        }
        assertTrue(NameColor.PALETTE.length >= 12);
    }

    @Test
    void usesEveryColorRoughlyEvenly() {
        int samples = 12_000;
        int[] counts = new int[NameColor.PALETTE.length];
        for (int i = 0; i < samples; i++) {
            int color = NameColor.of("Player" + i);
            int index = indexOf(color);
            assertTrue(index >= 0);
            counts[index]++;
        }
        double expected = (double) samples / counts.length;
        for (int count : counts) {
            assertTrue(count > expected * 0.8 && count < expected * 1.2, "uneven: " + count);
        }
    }

    @Test
    void handlesNonAsciiNames() {
        assertTrue(indexOf(NameColor.of("Bình")) >= 0);
    }

    private static int indexOf(int color) {
        for (int i = 0; i < NameColor.PALETTE.length; i++) if (NameColor.PALETTE[i] == color) return i;
        return -1;
    }
}
