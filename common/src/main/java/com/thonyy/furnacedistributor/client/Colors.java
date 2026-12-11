package com.thonyy.furnacedistributor.client;

import net.minecraft.util.Mth;

/** ARGB helpers that newer Minecraft versions provide as {@code ARGB}. */
public final class Colors {
    public static int alpha(int color) {
        return color >>> 24;
    }

    public static int multiplyAlpha(int color, float factor) {
        int alpha = Math.round(alpha(color) * Mth.clamp(factor, 0f, 1f));
        return alpha << 24 | color & 0x00FFFFFF;
    }

    /** Linear interpolation of each channel, {@code t} from 0 (first) to 1 (second). */
    public static int linearLerp(float t, int first, int second) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = first >>> shift & 0xFF;
            int to = second >>> shift & 0xFF;
            result |= Mth.clamp(Math.round(Mth.lerp(t, from, to)), 0, 255) << shift;
        }
        return result;
    }

    private Colors() { }
}
