package com.thonyy.furnacedistributor.client;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;

import java.util.List;
import java.util.Optional;

/** Splits a long distribution result in the action bar into lines that fit the screen. */
public final class ActionBarLines {
    public static final int LINE_HEIGHT = 12;

    /** The lines to draw instead of {@code message}, or null to draw it unchanged. */
    public static List<Component> wrap(Font font, Component message, int screenWidth) {
        int available = Math.max(1, screenWidth - 40);
        if (message == null || !isDistributionResult(message) || font.width(message) <= available) return null;
        return lines(font, message, available);
    }

    /** Splits {@code message} into styled lines no wider than {@code width}. */
    static List<Component> lines(Font font, Component message, int width) {
        return font.getSplitter().splitLines(message, width, Style.EMPTY).stream().<Component>map(part -> {
            var line = Component.empty();
            part.visit((style, text) -> {
                line.append(Component.literal(text).setStyle(style));
                return Optional.empty();
            }, Style.EMPTY);
            return line;
        }).toList();
    }

    /** Lines grow upward from the vanilla position so the last line stays above the hotbar. */
    public static int lineY(int y, int index, int count) {
        return y - (count - 1 - index) * LINE_HEIGHT;
    }

    private static boolean isDistributionResult(Component message) {
        return message.getContents() instanceof TranslatableContents text
                && (text.getKey().equals("message.furnacedistributor.distributed_items")
                    || text.getKey().equals("message.furnacedistributor.distributed_none"));
    }

    private ActionBarLines() { }
}
