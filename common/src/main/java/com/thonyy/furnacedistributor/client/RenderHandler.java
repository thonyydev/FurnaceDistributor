package com.thonyy.furnacedistributor.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.thonyy.furnacedistributor.logic.FurnaceArea;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Draws selection outlines and the held-item preview after the level's translucent pass. */
public final class RenderHandler {
    private record Outline(AABB box, int color) { }

    /** Half the diagonal of a ground item scaled by 0.5, with margin for larger resource-pack models. */
    private static final double PREVIEW_RADIUS = 0.75;

    /** {@code pose} is the level pose (camera rotation applied, camera position not yet subtracted). */
    public static void render(PoseStack pose, Camera camera, Frustum frustum) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.options.hideGui || mc.screen != null
                || !mc.player.isAlive() || mc.player.isSpectator()) return;
        if (FurnaceSelectionHandler.getFirstPos() == null && Collector.getFirstCollectPos() == null) return;
        List<Outline> outlines = new ArrayList<>();
        BlockPos first = FurnaceSelectionHandler.getFirstPos();
        BlockPos second = FurnaceSelectionHandler.getSecondPos();
        BlockPos preview = FurnaceSelectionHandler.isInSelectionMode()
                ? FurnaceSelectionHandler.getLookingAtPos(mc) : null;
        if (!SelectionPreview.isSupportedFurnace(mc, preview)) preview = null;
        if (first != null) {
            block(outlines, first, 0xCC00FF00);
            if (second != null) {
                area(outlines, first, second, 0xCC0080FF, 0.02);
                block(outlines, second, 0xCC00FFFF);
                BlockPos chest = FurnaceSelectionHandler.getLinkedChest();
                if (chest != null) block(outlines, chest, 0xCCFFAA00);
            } else if (preview != null) {
                area(outlines, first, preview, 0x80FFFF00, 0.01);
                block(outlines, preview, 0xFFFFFF00);
            }
        }
        BlockPos collectFirst = Collector.getFirstCollectPos();
        BlockPos collectSecond = Collector.getSecondCollectPos();
        if (collectFirst != null) {
            block(outlines, collectFirst, 0xCCB233FF);
            if (collectSecond == null && Collector.isInCollectionMode()) {
                BlockPos target = FurnaceSelectionHandler.getLookingAtPos(mc);
                if (SelectionPreview.isSupportedFurnace(mc, target)) collectSecond = target;
            }
            if (collectSecond != null) {
                area(outlines, collectFirst, collectSecond, 0xCCB233FF, 0.02);
                block(outlines, collectSecond, 0xCCE566FF);
            }
        }
        ItemStack held = mc.player.getMainHandItem();
        List<BlockPos> positions = first != null && second == null && preview != null
                && ClientConfig.get().showItemPreview && !held.isEmpty()
                ? SelectionPreview.get(mc, first, preview).positions() : List.of();
        List<BlockPos> furnaces = positions.isEmpty() ? List.of()
                : visiblePreview(positions, frustum, ClientConfig.get().maxPreviewItems, PREVIEW_RADIUS);
        if (outlines.isEmpty() && furnaces.isEmpty()) return;

        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 view = camera.getPosition();
        pose.pushPose();
        pose.translate(-view.x, -view.y, -view.z);
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (Outline outline : outlines) {
            int color = outline.color;
            LevelRenderer.renderLineBox(pose, lines, outline.box, (color >> 16 & 0xFF) / 255f,
                    (color >> 8 & 0xFF) / 255f, (color & 0xFF) / 255f, (color >>> 24) / 255f);
        }
        buffers.endBatch(RenderType.lines());
        float bobbing = (float) Math.sin((System.currentTimeMillis() % 3000L) / 3000.0 * Math.PI * 2) * 0.1f;
        for (BlockPos pos : furnaces) {
            Vec3 location = Vec3.atCenterOf(pos).add(0, 0.8 + bobbing, 0);
            pose.pushPose();
            pose.translate(location.x, location.y, location.z);
            pose.mulPose(camera.rotation());
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.scale(0.5f, 0.5f, 0.5f);
            mc.getItemRenderer().renderStatic(held, ItemDisplayContext.GROUND, 0xF000F0, OverlayTexture.NO_OVERLAY,
                    pose, buffers, mc.level, 0);
            pose.popPose();
        }
        buffers.endBatch();
        pose.popPose();
    }

    private static List<BlockPos> visiblePreview(List<BlockPos> positions, Frustum frustum, int limit, double radius) {
        List<BlockPos> visible = new ArrayList<>();
        for (BlockPos pos : positions) {
            double x = pos.getX() + 0.5, y = pos.getY() + 1.3, z = pos.getZ() + 0.5;
            if (frustum != null && !frustum.isVisible(new AABB(x - radius, y - radius - 0.1, z - radius,
                    x + radius, y + radius + 0.1, z + radius))) continue;
            visible.add(pos);
            if (visible.size() == limit) break;
        }
        return List.copyOf(visible);
    }

    private static void block(List<Outline> outlines, BlockPos pos, int color) {
        if (!ClientConfig.get().showOutlines) return;
        outlines.add(new Outline(new AABB(pos).inflate(0.003), glow(color)));
        outlines.add(new Outline(new AABB(pos).inflate(0.001), color));
    }

    private static void area(List<Outline> outlines, BlockPos first, BlockPos second, int color, double glowSize) {
        if (!ClientConfig.get().showOutlines) return;
        var bounds = FurnaceArea.bounds(first, second);
        AABB box = new AABB(bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX() + 1.0, bounds.maxY() + 1.0, bounds.maxZ() + 1.0);
        outlines.add(new Outline(box.inflate(glowSize), glow(color)));
        outlines.add(new Outline(box, color));
    }

    private static int glow(int color) { return ((int) ((color >>> 24) * 0.35f) << 24) | (color & 0xFFFFFF); }
    private RenderHandler() { }
}
