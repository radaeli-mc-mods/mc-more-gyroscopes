/* Derived from Aeroworks 1.5.0 by mred231 (MIT code). See META-INF/licenses/Aeroworks-NOTICE.txt. */
package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class GyroscopeBlock extends KineticBlock implements IBE<GyroscopeBlockEntity>, GyroBlock {
   public static final EnumProperty<Direction> FACING = EnumProperty.create("facing", Direction.class, new Direction[]{Direction.UP, Direction.DOWN});
   /** The standard gyroscope's girder cage fills its block, so outline and collision are the full cube. */
   private static final VoxelShape OUTLINE = box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);

   private static final VoxelShape SLAB_DOWN = box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);
   private static final VoxelShape SLAB_UP = box(0.0, 8.0, 0.0, 16.0, 16.0, 16.0);
   private final GyroVariant variant;

   public GyroscopeBlock(Properties properties, GyroVariant variant) {
      super(properties);
      this.variant = variant;
      this.registerDefaultState((BlockState)this.defaultBlockState().setValue(FACING, Direction.DOWN));
   }

   protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
      builder.add(new Property[]{FACING});
      super.createBlockStateDefinition(builder);
   }

   public BlockState getStateForPlacement(BlockPlaceContext context) {
      Direction clicked = context.getClickedFace();
      Direction facing = clicked == Direction.DOWN ? Direction.UP : Direction.DOWN;
      return (BlockState)this.defaultBlockState().setValue(FACING, facing);
   }

   public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.variant == GyroVariant.SLAB ? slabShape(state) : OUTLINE;
   }

   public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
      return this.variant == GyroVariant.SLAB ? slabShape(state) : OUTLINE;
   }

   private static VoxelShape slabShape(BlockState state) {
      return state.getValue(FACING) == Direction.DOWN ? SLAB_DOWN : SLAB_UP;
   }

   @Override
   public GyroVariant variant() {
      return this.variant;
   }

   @Override
   public Direction mountDirection(BlockState state) {
      return state.getValue(FACING);
   }

   public Axis getRotationAxis(BlockState state) {
      return Axis.Y;
   }

   public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
      return face == state.getValue(FACING);
   }

   public Class<GyroscopeBlockEntity> getBlockEntityClass() {
      return GyroscopeBlockEntity.class;
   }

   public BlockEntityType<? extends GyroscopeBlockEntity> getBlockEntityType() {
      return (BlockEntityType<? extends GyroscopeBlockEntity>)GyroscopeRegistry.GYROSCOPE_ENTITY.get();
   }

   @Override
   protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
         InteractionHand hand, BlockHitResult hit) {
      return GyroBlock.leaveWrenchToCreate(stack, player, hand);
   }

   @Override
   protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
      return GyroBlock.openScreenOnUse(level, pos, player);
   }
}

