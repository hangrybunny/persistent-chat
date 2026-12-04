package dev.liqw.persistentchat.utils;

import java.nio.charset.StandardCharsets;

/**
 * Picks a stable chat color for an account name. The hash and palette are part of the public behaviour:
 * changing either recolors every player.
 */
public final class NameColor {
    // Bright, mutually distinct colors that stay readable on the dark translucent chat background.
    static final int[] PALETTE = {
            0xFF9F43, // orange
            0xFACC15, // gold
            0xA3E635, // lime
            0x4ADE80, // green
            0x2DD4BF, // teal
            0x22D3EE, // cyan
            0x60A5FA, // sky blue
            0x818CF8, // periwinkle
            0xC084FC, // violet
            0xE879F9, // magenta
            0xF472B6, // pink
            0xE2C799, // sand
    };

    private static final int FNV_OFFSET_BASIS = 0x811C9DC5;
    private static final int FNV_PRIME = 0x01000193;

    private NameColor() {}

    /** Returns a 0xRRGGBB color for the exact (case-sensitive) name. */
    public static int of(String name) {
        return PALETTE[Integer.remainderUnsigned(hash(name), PALETTE.length)];
    }

    /** 32-bit FNV-1a over the UTF-8 bytes of the name. */
    static int hash(String name) {
        int hash = FNV_OFFSET_BASIS;
        for (byte b : name.getBytes(StandardCharsets.UTF_8)) {
            hash ^= b & 0xFF;
            hash *= FNV_PRIME;
        }
        return hash;
    }
}
