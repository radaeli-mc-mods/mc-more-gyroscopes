package com.radaeli.createmoregyroscopes.gyroscope;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.radaeli.createmoregyroscopes.client.GyroscopePartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.theme.Color;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Renderer for the non-kinetic M3 gyroscopes (Electric FE, Passive, Mini Battery).
 * Always renders redstone X/Z strips plus the emissive indicators (blinking LED on Electric,
 * 6-segment emissive battery progress bar on Mini Battery), and renders the gimbaled rotor
 * when Flywheel visualization is disabled.
 */
public class PoweredGyroRenderer extends SafeBlockEntityRenderer<PoweredGyroBlockEntity> {
    private static final int REDSTONE_OFF = 0xFF560001;
    private static final int REDSTONE_ON = 0xFFCD0000;
    public static final int LED_GREEN = 0xFF6BE06B;
    public static final int LED_AMBER = 0xFFFFD166;
    public static final int LED_RED = 0xFFFF4D4D;
    public static final int LED_OFF = 0xFF1C2920;
    public static final int BAR_UNLIT = 0xFF1A1B20;
    public static final int BATTERY_SEGMENTS = 6;

    public PoweredGyroRenderer(Context context) {
    }

    @Override
    protected void renderSafe(PoweredGyroBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        BlockState state = be.getBlockState();
        GyroVariant variant = be.variant();
        Direction mount = ((GyroBlock) state.getBlock()).mountDirection(state);

        renderRedstoneStrips(be, state, variant, mount, partialTicks, ms, buffer, light);
        if (variant == GyroVariant.ELECTRIC) {
            renderElectricLed(be, state, mount, ms, buffer, light);
            renderMotionBlurTrails(be, state, variant, mount, partialTicks, ms, buffer, light);
        } else if (variant == GyroVariant.MINI_BATTERY) {
            renderBatteryProgressBar(be, state, mount, ms, buffer, light);
            renderMotionBlurTrails(be, state, variant, mount, partialTicks, ms, buffer, light);
        }

        if (!VisualizationManager.supportsVisualization(be.getLevel())) {
            VertexConsumer vb = buffer.getBuffer(RenderType.cutout());
            float flywheelSpeed = be.visualSpeedAt(partialTicks) * GyroscopePose.visualSpinMultiplier(variant) * 3.0F / 10.0F;
            float flywheelAngle = be.getAngle() + flywheelSpeed * partialTicks;
            ClientSubLevel subLevel = Sable.HELPER.getContainingClient(be);
            Quaternionf comp = subLevel != null && GyroscopePose.isGimballed(variant)
                    ? new Quaternionf(subLevel.renderPose(partialTicks).orientation()).invert()
                    : null;
            Vector3f offset = GyroscopePose.rotorOffset(variant, mount);
            Quaternionf spin = GyroscopePose.rotorSpin(variant, state, (float) Math.toRadians(flywheelAngle), 0.0F, new Quaternionf());

            ms.pushPose();
            if (comp != null) {
                Vector3f pivot = GyroscopePose.compensationPivot(variant, mount);
                ms.translate(pivot.x, pivot.y, pivot.z);
                ms.mulPose(comp);
                ms.translate(-pivot.x, -pivot.y, -pivot.z);
            }
            CachedBuffers.partial(GyroscopePartialModels.rotor(variant), state)
                    .translate(0.5F + offset.x, 0.5F + offset.y, 0.5F + offset.z)
                    .rotate(GyroscopePose.rotorRest(variant, mount, new Quaternionf()))
                    .rotate(spin)
                    .translate(-0.5F, -0.5F, -0.5F)
                    .light(light)
                    .renderInto(ms, vb);
            ms.popPose();
        }
    }

    private static void renderRedstoneStrips(
            PoweredGyroBlockEntity be, BlockState state, GyroVariant variant, Direction mount,
            float partialTicks, PoseStack ms, MultiBufferSource buffer, int light) {
        VertexConsumer vb = buffer.getBuffer(RenderType.cutout());
        ms.pushPose();
        orientMount(ms, mount);
        CachedBuffers.partial(GyroscopePartialModels.indicator(variant), state)
                .color(Color.mixColors(REDSTONE_OFF, REDSTONE_ON, be.indicatorZAt(partialTicks)))
                .light(light)
                .renderInto(ms, vb);
        CachedBuffers.partial(GyroscopePartialModels.indicator(variant), state)
                .translate(0.5F, 0.0F, 0.5F)
                .rotateYDegrees(90.0F)
                .translate(-0.5F, 0.0F, -0.5F)
                .color(Color.mixColors(REDSTONE_OFF, REDSTONE_ON, be.indicatorXAt(partialTicks)))
                .light(light)
                .renderInto(ms, vb);
        ms.popPose();
    }

    private static void renderMotionBlurTrails(
            PoweredGyroBlockEntity be, BlockState state, GyroVariant variant, Direction mount,
            float partialTicks, PoseStack ms, MultiBufferSource buffer, int light) {
        float rpm = be.visualSpeedAt(partialTicks);
        float absRpm = Math.abs(rpm);
        float blur = Math.clamp((absRpm - 64.0F) / (256.0F - 64.0F), 0.0F, 1.0F);
        if (blur <= 0.01F) {
            return;
        }
        float flywheelSpeed = rpm * GyroscopePose.visualSpinMultiplier(variant) * 3.0F / 10.0F;
        float flywheelAngle = be.getAngle() + flywheelSpeed * partialTicks;
        ClientSubLevel subLevel = Sable.HELPER.getContainingClient(be);
        Quaternionf comp = subLevel != null && GyroscopePose.isGimballed(variant)
                ? new Quaternionf(subLevel.renderPose(partialTicks).orientation()).invert()
                : null;
        Vector3f offset = GyroscopePose.rotorOffset(variant, mount);
        Quaternionf rest = GyroscopePose.rotorRest(variant, mount, new Quaternionf());
        VertexConsumer translucentVb = buffer.getBuffer(RenderType.translucent());
        float sign = Math.signum(rpm);

        float[] trailOffsets = { -16.0F, -32.0F };
        float[] trailScales = { 0.996F, 0.992F };
        int[] trailAlphas = { Math.round(80 * blur), Math.round(40 * blur) };
        int[][] trailRgb = { { 255, 240, 200 }, { 255, 232, 185 } };

        for (int i = 0; i < trailOffsets.length; i++) {
            float trailRad = (float) Math.toRadians(trailOffsets[i] * sign);
            Quaternionf spin = GyroscopePose.rotorSpin(variant, state,
                    (float) Math.toRadians(flywheelAngle) + trailRad, 0.0F, new Quaternionf());
            ms.pushPose();
            if (comp != null) {
                Vector3f pivot = GyroscopePose.compensationPivot(variant, mount);
                ms.translate(pivot.x, pivot.y, pivot.z);
                ms.mulPose(comp);
                ms.translate(-pivot.x, -pivot.y, -pivot.z);
            }
            ms.translate(0.5F + offset.x, 0.5F + offset.y, 0.5F + offset.z);
            ms.scale(trailScales[i], trailScales[i], trailScales[i]);
            ms.translate(-0.5F - offset.x, -0.5F - offset.y, -0.5F - offset.z);

            CachedBuffers.partial(GyroscopePartialModels.rotor(variant), state)
                    .translate(0.5F + offset.x, 0.5F + offset.y, 0.5F + offset.z)
                    .rotate(rest)
                    .rotate(spin)
                    .translate(-0.5F, -0.5F, -0.5F)
                    .color(trailRgb[i][0], trailRgb[i][1], trailRgb[i][2], trailAlphas[i])
                    .light(light)
                    .renderInto(ms, translucentVb);
            ms.popPose();
        }
    }

    private static void renderElectricLed(
            PoweredGyroBlockEntity be, BlockState state, Direction mount,
            PoseStack ms, MultiBufferSource buffer, int light) {
        long timeMs = System.currentTimeMillis();
        PoweredGyroBlockEntity.LedMode mode = be.ledMode();
        boolean lit;
        int color;
        if (mode == PoweredGyroBlockEntity.LedMode.ACTIVE) {
            lit = ((timeMs / 550L) & 1L) == 0L;
            color = lit ? LED_GREEN : LED_OFF;
        } else if (mode == PoweredGyroBlockEntity.LedMode.LOW) {
            lit = ((timeMs / 260L) & 1L) == 0L;
            color = lit ? LED_AMBER : LED_OFF;
        } else {
            lit = false;
            color = LED_OFF;
        }
        VertexConsumer vb = buffer.getBuffer(RenderType.cutout());
        ms.pushPose();
        orientMount(ms, mount);
        CachedBuffers.partial(GyroscopePartialModels.ELECTRIC_LED, state)
                .color(color)
                .light(lit ? LightTexture.FULL_BRIGHT : light)
                .renderInto(ms, vb);
        ms.popPose();
    }

    private static void renderBatteryProgressBar(
            PoweredGyroBlockEntity be, BlockState state, Direction mount,
            PoseStack ms, MultiBufferSource buffer, int light) {
        float fraction = be.chargeFraction();
        boolean blinkOn = ((System.currentTimeMillis() / 260L) & 1L) == 0L;
        ms.pushPose();
        orientMount(ms, mount);
        renderBatterySegments(state, fraction, blinkOn, ms, buffer, light);
        ms.popPose();
    }

    /** Renders the 6-segment emissive battery progress bar around all four horizontal faces of the battery cell. */
    public static void renderBatterySegments(
            BlockState state, float fraction, boolean blinkOn,
            PoseStack ms, MultiBufferSource buffer, int light) {
        int litCount = fraction <= 0.0F ? 0 : Math.clamp(Math.round(fraction * BATTERY_SEGMENTS), 1, BATTERY_SEGMENTS);
        boolean criticalBlinkOff = fraction > 0.0F && fraction <= 0.15F && !blinkOn;
        int litColor = fraction <= 0.20F ? LED_RED : fraction <= 0.55F ? LED_AMBER : LED_GREEN;

        VertexConsumer vb = buffer.getBuffer(RenderType.cutout());
        for (int face = 0; face < 4; face++) {
            float yaw = face * 90.0F;
            for (int i = 0; i < BATTERY_SEGMENTS; i++) {
                boolean isLit = i < litCount && !criticalBlinkOff;
                // On the north face (z=3.99), viewer's left-to-right runs from x=10 down to x=5.
                float dx = (5 - i) / 16.0F;
                CachedBuffers.partial(GyroscopePartialModels.MINI_BATTERY_SEGMENT, state)
                        .translate(0.5F, 0.0F, 0.5F)
                        .rotateYDegrees(yaw)
                        .translate(-0.5F + dx, 0.0F, -0.5F)
                        .color(isLit ? litColor : BAR_UNLIT)
                        .light(isLit ? LightTexture.FULL_BRIGHT : light)
                        .renderInto(ms, vb);
            }
        }
    }

    private static void orientMount(PoseStack ms, Direction mount) {
        if (mount != Direction.DOWN) {
            ms.translate(0.5F, 0.5F, 0.5F);
            ms.mulPose(GyroscopePose.mount(mount, new Quaternionf()));
            ms.translate(-0.5F, -0.5F, -0.5F);
        }
    }
}
