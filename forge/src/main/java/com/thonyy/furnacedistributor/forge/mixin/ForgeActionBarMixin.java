package com.thonyy.furnacedistributor.forge.mixin;

import com.thonyy.furnacedistributor.client.ActionBarLines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/** Forge draws the action bar in its own overlay; wrap long distribution results there as on Fabric. */
@Mixin(ForgeGui.class)
public abstract class ForgeActionBarMixin extends Gui {
    private ForgeActionBarMixin(Minecraft minecraft, ItemRenderer itemRenderer) {
        super(minecraft, itemRenderer);
    }

    @Redirect(method = "renderRecordOverlay", at = @At(value = "INVOKE", target =
            "Lnet/minecraftforge/client/gui/overlay/ForgeGui;drawBackdrop(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;III)V"))
    private void furnacedistributor$backdrop(ForgeGui gui, GuiGraphics graphics, Font font, int y, int width, int color) {
        List<Component> lines = ActionBarLines.wrap(font, overlayMessageString, graphics.guiWidth());
        if (lines == null) {
            drawBackdrop(graphics, font, y, width, color);
            return;
        }
        for (int i = 0; i < lines.size(); i++) {
            drawBackdrop(graphics, font, ActionBarLines.lineY(y, i, lines.size()), font.width(lines.get(i)), color);
        }
    }

    @Redirect(method = "renderRecordOverlay", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/gui/GuiGraphics;drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;III)I"))
    private int furnacedistributor$text(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int color) {
        List<Component> lines = ActionBarLines.wrap(font, overlayMessageString, graphics.guiWidth());
        if (lines == null) return graphics.drawString(font, text, x, y, color);
        int end = 0;
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            end = graphics.drawString(font, line.getVisualOrderText(), -font.width(line) / 2,
                    ActionBarLines.lineY(y, i, lines.size()), color);
        }
        return end;
    }
}
