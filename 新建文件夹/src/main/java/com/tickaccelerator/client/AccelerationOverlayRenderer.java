package com.tickaccelerator.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tickaccelerator.accel.ActiveAcceleration;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.Locale;
import java.util.Map;

/**
 * Draws the acceleration readout directly on every face of the accelerated machine, in the style of a
 * "x1024 永久" / "x1024 Permanent" / "x128 59s" block-face stamp. The text is depth-tested, so it behaves like text
 * painted onto the machine surface rather than a floating name tag.
 */
public final class AccelerationOverlayRenderer {
    private static final double MAX_DISTANCE_SQ = 64.0D * 64.0D;
    private static final double BLOCK_FACE_OFFSET = 0.516D;
    private static final float TEXT_SCALE = 0.02F;
    private static final float MAX_LABEL_WIDTH = 0.92F;
    private static final Direction[] DIRECTIONS = Direction.values();

    private AccelerationOverlayRenderer() {
    }

    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }

        Map<BlockPos, ActiveAcceleration> entries =
                ClientAccelerationCache.forDimension(level.dimension().location());
        if (entries.isEmpty()) {
            return;
        }

        Camera camera = event.getCamera();
        Vec3 cameraPos = camera.getPosition();
        long gameTime = level.getGameTime();
        PoseStack poseStack = event.getPoseStack();
        Font font = minecraft.font;

        // A private immediate buffer keeps these glyphs out of the level renderer's pending batches.
        try (ByteBufferBuilder byteBuffer = new ByteBufferBuilder(256)) {
            MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(byteBuffer);

            for (Map.Entry<BlockPos, ActiveAcceleration> entry : entries.entrySet()) {
                ActiveAcceleration acceleration = entry.getValue();
                if (!acceleration.isActive(gameTime)) {
                    continue;
                }

                BlockPos pos = entry.getKey();
                if (!level.isLoaded(pos)) {
                    continue;
                }

                double dx = pos.getX() + 0.5D - cameraPos.x;
                double dy = pos.getY() + 0.5D - cameraPos.y;
                double dz = pos.getZ() + 0.5D - cameraPos.z;
                if (dx * dx + dy * dy + dz * dz > MAX_DISTANCE_SQ) {
                    continue;
                }

                BlockState state = level.getBlockState(pos);
                if (state.isAir()) {
                    continue;
                }

                String label;
                if (acceleration.isPermanent()) {
                    label = "x" + acceleration.multiplier() + " "
                            + Component.translatable("duration.tickaccelerator.permanent").getString();
                } else {
                    long seconds = Math.max(0L, (acceleration.remainingTicks(gameTime) + 19L) / 20L);
                    label = (String.format(Locale.ROOT, "x%d %ds", acceleration.multiplier(), seconds));
                }
                float labelWidth = Math.max(1.0F, (float) font.width(label));
                // Longer localized words such as "Permanent" must fit on a single block face.
                float scale = Math.min(TEXT_SCALE, MAX_LABEL_WIDTH / labelWidth);
                float textX = -labelWidth / 2.0F;

                poseStack.pushPose();
                poseStack.translate(dx, dy, dz);
                for (Direction face : DIRECTIONS) {
                    poseStack.pushPose();
                    moveToFace(poseStack, face);
                    poseStack.scale(scale, -scale, scale);
                    Matrix4f matrix = poseStack.last().pose();
                    font.drawInBatch(label, textX, 0.0F, 0xFFFFFFFF, false, matrix, buffers,
                            Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
                    poseStack.popPose();
                }
                poseStack.popPose();
            }

            buffers.endBatch();
        }
    }

    private static void moveToFace(PoseStack poseStack, Direction face) {
        switch (face) {
            case UP -> {
                poseStack.translate(0.0D, BLOCK_FACE_OFFSET, 0.0D);
                poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F));
            }
            case DOWN -> {
                poseStack.translate(0.0D, -BLOCK_FACE_OFFSET, 0.0D);
                poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
            }
            case NORTH -> {
                poseStack.translate(0.0D, 0.0D, -BLOCK_FACE_OFFSET);
                poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            }
            case SOUTH -> poseStack.translate(0.0D, 0.0D, BLOCK_FACE_OFFSET);
            case WEST -> {
                poseStack.translate(-BLOCK_FACE_OFFSET, 0.0D, 0.0D);
                poseStack.mulPose(Axis.YP.rotationDegrees(-90.0F));
            }
            case EAST -> {
                poseStack.translate(BLOCK_FACE_OFFSET, 0.0D, 0.0D);
                poseStack.mulPose(Axis.YP.rotationDegrees(90.0F));
            }
            default -> throw new IllegalArgumentException("Unknown direction: " + face);
        }
    }
}
