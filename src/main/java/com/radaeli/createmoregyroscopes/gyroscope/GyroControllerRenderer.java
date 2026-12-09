package com.radaeli.createmoregyroscopes.gyroscope;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.radaeli.createmoregyroscopes.client.GyroscopePartialModels;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import java.util.Map;
import java.util.WeakHashMap;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Master gimbal of the Gyro Controller (visual guide §16). The baked model is the fixed frame; this renderer draws
 * the brass outer ring tilted about the posts' axis, the inner ring tilted about the pins' axis and the rotor
 * spinning on top, so the block shows the attitude the controller commands. The rings ease toward a new target
 * instead of snapping, and the rotor spins only while the controller governs a ship.
 */
public class GyroControllerRenderer extends SafeBlockEntityRenderer<GyroControllerBlockEntity> {
    /** Gimbal pivot in block units: exported parts sit in world position around (8, 10, 8) px. */
    static final float PIVOT_X = 0.5F, PIVOT_Y = 10.0F / 16.0F, PIVOT_Z = 0.5F;
    /** Fraction of the remaining angle the rings close per second, and the rotor's full speed in degrees/s. */
    private static final float EASE_PER_SECOND = 4.0F;
    private static final float ROTOR_DEG_PER_SECOND = 540.0F;

    private final Map<GyroControllerBlockEntity, Anim> anims = new WeakHashMap<>();

    public GyroControllerRenderer(Context context) {
    }

    private static final class Anim {
        float tiltX, tiltZ, rotor, speed;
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

        GyroProfile settings = be.settings();
        float targetX = (float) settings.targetAngleXDeg();
        float targetZ = (float) settings.targetAngleZDeg();
        float ease = first ? 1.0F : 1.0F - (float) Math.exp(-EASE_PER_SECOND * dt);
        anim.tiltX += (targetX - anim.tiltX) * ease;
        anim.tiltZ += (targetZ - anim.tiltZ) * ease;

        boolean governing = be.isOnSubLevel() && be.isActiveController();
        float targetSpeed = governing ? ROTOR_DEG_PER_SECOND : 0.0F;
        anim.speed += (targetSpeed - anim.speed) * (1.0F - (float) Math.exp(-1.5F * dt));
        anim.rotor = (anim.rotor + anim.speed * dt) % 360.0F;

        Direction facing = state.hasProperty(GyroControllerBlock.FACING)
                ? state.getValue(GyroControllerBlock.FACING) : Direction.NORTH;
        float[] local = modelAngles(facing, anim.tiltX, anim.tiltZ);

        VertexConsumer vb = buffer.getBuffer(RenderType.cutout());
        ms.pushPose();
        // Same turn the blockstate gives the baked frame (vanilla rotates models by -y degrees).
        ms.translate(0.5F, 0.0F, 0.5F);
        ms.mulPose(Axis.YP.rotationDegrees(-yRotation(facing)));
        ms.translate(-0.5F, 0.0F, -0.5F);

        ms.translate(PIVOT_X, PIVOT_Y, PIVOT_Z);
        ms.mulPose(Axis.XP.rotationDegrees(local[0]));
        draw(GyroscopePartialModels.CONTROLLER_OUTER_RING, state, ms, vb, light);
        ms.mulPose(Axis.ZP.rotationDegrees(local[1]));
        draw(GyroscopePartialModels.CONTROLLER_INNER_RING, state, ms, vb, light);
        ms.mulPose(Axis.YP.rotationDegrees(anim.rotor));
        draw(GyroscopePartialModels.CONTROLLER_ROTOR, state, ms, vb, light);
        ms.popPose();
    }

    private static void draw(PartialModel model, BlockState state, PoseStack ms, VertexConsumer vb, int light) {
        ms.pushPose();
        ms.translate(-PIVOT_X, -PIVOT_Y, -PIVOT_Z);
        CachedBuffers.partial(model, state).light(light).renderInto(ms, vb);
        ms.popPose();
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
     * index 0 turns the outer ring about the model's X (the posts), index 1 the inner ring about the model's Z (the
     * pins). Turning the model by y degrees sends its +X to grid +Z at 90, -X at 180 and -Z at 270.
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
