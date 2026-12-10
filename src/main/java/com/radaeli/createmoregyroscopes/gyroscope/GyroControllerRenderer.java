package com.radaeli.createmoregyroscopes.gyroscope;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.radaeli.createmoregyroscopes.client.GyroscopePartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import java.util.Map;
import java.util.WeakHashMap;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Swashplate of the Gyro Controller (visual guide §16). The baked model is the fixed casing; this renderer draws the
 * brass command plate tilted toward the controller's target attitude (scaled down so it stays inside the well) and
 * four pushrods that slide with the plate's edge, so the block shows the attitude it commands. The plate eases toward
 * a new target instead of snapping and turns slowly about its own axis only while the controller governs a ship.
 */
public class GyroControllerRenderer extends SafeBlockEntityRenderer<GyroControllerBlockEntity> {
    /** Plate pivot in block units: exported parts sit in world position around (8, 13.5, 8) px. */
    static final float PIVOT_X = 0.5F, PIVOT_Y = 13.5F / 16.0F, PIVOT_Z = 0.5F;
    /** Visual tilt per degree of target: ±45° of target shows as ±12°, which keeps 1 px clear of the well. */
    static final float VISUAL_SCALE = 12.0F / 45.0F;
    /** Where the north pushrod meets the plate's underside, relative to the pivot, in block units. */
    static final float ROD_CONTACT_Y = -0.5F / 16.0F, ROD_CONTACT_Z = -3.5F / 16.0F;
    /** Fraction of the remaining angle the plate closes per second, and its turning speed in degrees/s. */
    private static final float EASE_PER_SECOND = 4.0F;
    private static final float PLATE_DEG_PER_SECOND = 90.0F;

    private final Map<GyroControllerBlockEntity, Anim> anims = new WeakHashMap<>();

    public GyroControllerRenderer(Context context) {
    }

    private static final class Anim {
        float tiltX, tiltZ, spin, speed;
        long lastNanos = -1;
    }

    @Override
    protected void renderSafe(GyroControllerBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        BlockState state = be.getBlockState();
        Anim anim = anims.computeIfAbsent(be, ignored -> new Anim());
        long now = System.nanoTime();
        float dt = anim.lastNanos < 0 ? 0.0F : Math.min(0.25F, (now - anim.lastNanos) / 1.0e9F);
        boolean first = anim.lastNanos < 0;
        anim.lastNanos = now;

        // The applied target, not the stored one, so the plate follows Redstone Link offsets too.
        float targetX = (float) be.appliedTargetXDeg() * VISUAL_SCALE;
        float targetZ = (float) be.appliedTargetZDeg() * VISUAL_SCALE;
        float ease = first ? 1.0F : 1.0F - (float) Math.exp(-EASE_PER_SECOND * dt);
        anim.tiltX += (targetX - anim.tiltX) * ease;
        anim.tiltZ += (targetZ - anim.tiltZ) * ease;

        boolean governing = be.isOnSubLevel() && be.isActiveController();
        float targetSpeed = governing ? PLATE_DEG_PER_SECOND : 0.0F;
        anim.speed += (targetSpeed - anim.speed) * (1.0F - (float) Math.exp(-1.5F * dt));
        anim.spin = (anim.spin + anim.speed * dt) % 360.0F;

        Direction facing = state.hasProperty(GyroControllerBlock.FACING)
                ? state.getValue(GyroControllerBlock.FACING) : Direction.NORTH;
        float[] local = modelAngles(facing, anim.tiltX, anim.tiltZ);
        Quaternionf tilt = new Quaternionf().rotationX(local[0] * Mth.DEG_TO_RAD).rotateZ(local[1] * Mth.DEG_TO_RAD);

        VertexConsumer vb = buffer.getBuffer(RenderType.cutout());
        ms.pushPose();
        // Same turn the blockstate gives the baked casing (vanilla rotates models by -y degrees).
        ms.translate(0.5F, 0.0F, 0.5F);
        ms.mulPose(Axis.YP.rotationDegrees(-yRotation(facing)));
        ms.translate(-0.5F, 0.0F, -0.5F);

        // Plate: tilt about the pivot, then turn about its own axis.
        ms.pushPose();
        ms.translate(PIVOT_X, PIVOT_Y, PIVOT_Z);
        ms.mulPose(tilt);
        ms.mulPose(Axis.YP.rotationDegrees(anim.spin));
        ms.translate(-PIVOT_X, -PIVOT_Y, -PIVOT_Z);
        CachedBuffers.partial(GyroscopePartialModels.CONTROLLER_SWASHPLATE, state).light(light).renderInto(ms, vb);
        ms.popPose();

        // Pushrods: the north rod turned to each side, raised by as much as the plate's edge moved above it.
        for (int k = 0; k < 4; k++) {
            ms.pushPose();
            ms.translate(0.0F, pushrodLift(tilt, k * 90.0F), 0.0F);
            ms.translate(0.5F, 0.0F, 0.5F);
            ms.mulPose(Axis.YP.rotationDegrees(k * 90.0F));
            ms.translate(-0.5F, 0.0F, -0.5F);
            CachedBuffers.partial(GyroscopePartialModels.CONTROLLER_PUSHROD, state).light(light).renderInto(ms, vb);
            ms.popPose();
        }
        ms.popPose();
    }

    /** Vertical travel of the pushrod turned {@code yawDeg} about the block's Y, for a plate tilted by {@code tilt}. */
    static float pushrodLift(Quaternionf tilt, float yawDeg) {
        Vector3f contact = new Vector3f(0.0F, ROD_CONTACT_Y, ROD_CONTACT_Z).rotateY(yawDeg * Mth.DEG_TO_RAD);
        return tilt.transform(contact).y - ROD_CONTACT_Y;
    }

    /** Blockstate y rotation of each facing (blockstates/gyro_controller.json). */
    static int yRotation(Direction facing) {
        return switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
    }

    /**
     * The ship-grid target tilt (X, Z) expressed on the model's own axes once the frame is turned for {@code facing}:
     * index 0 tilts the plate about the model's X, index 1 about the model's Z. Turning the model by y degrees sends its +X to grid +Z at 90, -X at 180 and -Z at 270.
     */
    static float[] modelAngles(Direction facing, float gridX, float gridZ) {
        return switch (facing) {
            case EAST -> new float[] {gridZ, -gridX};
            case SOUTH -> new float[] {-gridX, -gridZ};
            case WEST -> new float[] {-gridZ, gridX};
            default -> new float[] {gridX, gridZ};
        };
    }
}
