package com.thonyy.furnacedistributor.mixin;

import com.thonyy.furnacedistributor.client.ActionBarLines;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/** Wraps long distribution results in the vanilla action bar (Fabric; Forge draws it in ForgeGui). */
@Mixin(Gui.class)
public abstract class DistributionActionBarMixin {
    @Shadow private Component overlayMessageString;

    @Shadow
    private void drawBackdrop(GuiGraphics graphics, Font font, int y, int width, int color) {
        throw new AssertionError();
    }

    // The overlay message is the first backdrop and the first Component text drawn in render().
    @Redirect(method = "render", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/client/gui/Gui;drawBackdrop(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;III)V"))
    private void furnacedistributor$backdrop(Gui gui, GuiGraphics graphics, Font font, int y, int width, int color) {
        List<Component> lines = ActionBarLines.wrap(font, overlayMessageString, graphics.guiWidth());
        if (lines == null) {
            drawBackdrop(graphics, font, y, width, color);
            return;
        }
        for (int i = 0; i < lines.size(); i++) {
            drawBackdrop(graphics, font, ActionBarLines.lineY(y, i, lines.size()), font.width(lines.get(i)), color);
        }
    }

    @Redirect(method = "render", at = @At(value = "INVOKE", ordinal = 0, target =
            "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)I"))
    private int furnacedistributor$text(GuiGraphics graphics, Font font, Component message, int x, int y, int color) {
        List<Component> lines = message == overlayMessageString ? ActionBarLines.wrap(font, message, graphics.guiWidth()) : null;
        if (lines == null) return graphics.drawString(font, message, x, y, color);
        int end = 0;
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            end = graphics.drawString(font, line, -font.width(line) / 2, ActionBarLines.lineY(y, i, lines.size()), color);
        }
        return end;
    }
}
