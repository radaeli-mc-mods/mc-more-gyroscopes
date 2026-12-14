package com.radaeli.createmoregyroscopes;

import com.mojang.serialization.Codec;
import com.radaeli.createmoregyroscopes.gyroscope.GyroBlock;
import com.radaeli.createmoregyroscopes.gyroscope.GyroControllerBlock;
import com.radaeli.createmoregyroscopes.gyroscope.GyroControllerBlockEntity;
import com.radaeli.createmoregyroscopes.gyroscope.GyroVariant;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeBlock;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeBlockEntity;
import com.radaeli.createmoregyroscopes.gyroscope.InlineGyroscopeBlock;
import com.radaeli.createmoregyroscopes.gyroscope.MiniBatteryGyroscopeBlock;
import com.radaeli.createmoregyroscopes.gyroscope.MiniBatteryGyroscopeItem;
import com.radaeli.createmoregyroscopes.gyroscope.MiniGyroscopeBlock;
import com.radaeli.createmoregyroscopes.gyroscope.PoweredGyroBlock;
import com.radaeli.createmoregyroscopes.gyroscope.PoweredGyroBlockEntity;
import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GyroscopeRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateMoreGyroscopes.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateMoreGyroscopes.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateMoreGyroscopes.MOD_ID);
    public static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreateMoreGyroscopes.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> CREATIVE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateMoreGyroscopes.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> GYROSCOPE_ENERGY =
            DATA_COMPONENTS.registerComponentType("gyroscope_energy",
                    builder -> builder.persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredBlock<GyroscopeBlock> GYROSCOPE = block(GyroVariant.STANDARD, p -> new GyroscopeBlock(p, GyroVariant.STANDARD));
    public static final DeferredBlock<GyroscopeBlock> SLAB_GYROSCOPE = block(GyroVariant.SLAB, p -> new GyroscopeBlock(p, GyroVariant.SLAB));
    public static final DeferredBlock<InlineGyroscopeBlock> INLINE_GYROSCOPE = block(GyroVariant.INLINE, InlineGyroscopeBlock::new);
    public static final DeferredBlock<MiniGyroscopeBlock> MINI_GYROSCOPE = block(GyroVariant.MINI, MiniGyroscopeBlock::new);
    public static final DeferredBlock<PoweredGyroBlock> ELECTRIC_GYROSCOPE = block(GyroVariant.ELECTRIC, p -> new PoweredGyroBlock(p, GyroVariant.ELECTRIC));
    public static final DeferredBlock<PoweredGyroBlock> PASSIVE_GYROSCOPE = block(GyroVariant.PASSIVE, p -> new PoweredGyroBlock(p, GyroVariant.PASSIVE));
    public static final DeferredBlock<MiniBatteryGyroscopeBlock> MINI_BATTERY_GYROSCOPE = block(GyroVariant.MINI_BATTERY, MiniBatteryGyroscopeBlock::new);
    public static final DeferredBlock<GyroControllerBlock> GYRO_CONTROLLER = BLOCKS.register("gyro_controller",
            () -> new GyroControllerBlock(metalProperties()));

    public static final DeferredItem<BlockItem> GYROSCOPE_ITEM = item(GYROSCOPE);
    public static final DeferredItem<BlockItem> SLAB_GYROSCOPE_ITEM = item(SLAB_GYROSCOPE);
    public static final DeferredItem<BlockItem> INLINE_GYROSCOPE_ITEM = item(INLINE_GYROSCOPE);
    public static final DeferredItem<BlockItem> MINI_GYROSCOPE_ITEM = item(MINI_GYROSCOPE);
    public static final DeferredItem<BlockItem> ELECTRIC_GYROSCOPE_ITEM = item(ELECTRIC_GYROSCOPE);
    public static final DeferredItem<BlockItem> PASSIVE_GYROSCOPE_ITEM = item(PASSIVE_GYROSCOPE);
    public static final DeferredItem<BlockItem> MINI_BATTERY_GYROSCOPE_ITEM = ITEMS.register(
            GyroVariant.MINI_BATTERY.id,
            () -> new MiniBatteryGyroscopeItem(MINI_BATTERY_GYROSCOPE.get(), new Item.Properties().stacksTo(1)));
    public static final DeferredItem<BlockItem> GYRO_CONTROLLER_ITEM = ITEMS.register("gyro_controller",
            () -> new BlockItem(GYRO_CONTROLLER.get(), new Item.Properties()) {
                @Override
                public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                    super.appendHoverText(stack, context, tooltip, flag);
                    tooltip.add(Component.translatable("tooltip." + CreateMoreGyroscopes.MOD_ID + ".gyro_controller.description")
                            .withStyle(ChatFormatting.GRAY));
                }
            });

    public static final Supplier<CreativeModeTab> GYROSCOPES_TAB = CREATIVE_TABS.register("gyroscopes",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + CreateMoreGyroscopes.MOD_ID + ".gyroscopes"))
                    .icon(() -> new ItemStack(SLAB_GYROSCOPE_ITEM.get()))
                    .displayItems((parameters, output) -> allTabItems().forEach(output::accept))
                    .build());

    public static final Supplier<BlockEntityType<GyroscopeBlockEntity>> GYROSCOPE_ENTITY = ENTITIES.register("gyroscope",
            () -> BlockEntityType.Builder.of((pos, state) -> new GyroscopeBlockEntity(entityType(), pos, state),
                    kineticBlocks().stream().map(Supplier::get).toArray(Block[]::new)).build(null));

    public static final Supplier<BlockEntityType<PoweredGyroBlockEntity>> POWERED_GYROSCOPE_ENTITY = ENTITIES.register("powered_gyroscope",
            () -> BlockEntityType.Builder.of((pos, state) -> new PoweredGyroBlockEntity(poweredEntityType(), pos, state),
                    poweredBlocks().stream().map(Supplier::get).toArray(Block[]::new)).build(null));

    public static final Supplier<BlockEntityType<GyroControllerBlockEntity>> GYRO_CONTROLLER_ENTITY = ENTITIES.register("gyro_controller",
            () -> BlockEntityType.Builder.of(GyroControllerBlockEntity::new, GYRO_CONTROLLER.get()).build(null));

    /** The four shaft-powered kinetic gyroscope blocks. */
    public static List<DeferredBlock<? extends Block>> kineticBlocks() {
        return List.of(GYROSCOPE, SLAB_GYROSCOPE, INLINE_GYROSCOPE, MINI_GYROSCOPE);
    }

    /** The three non-kinetic M3 gyroscope blocks (Electric FE, Passive, Mini Battery). */
    public static List<DeferredBlock<? extends Block>> poweredBlocks() {
        return List.of(ELECTRIC_GYROSCOPE, PASSIVE_GYROSCOPE, MINI_BATTERY_GYROSCOPE);
    }

    /** Every gyroscope block, in the order shown to players. */
    public static List<DeferredBlock<? extends Block>> blocks() {
        return List.of(GYROSCOPE, SLAB_GYROSCOPE, INLINE_GYROSCOPE, MINI_GYROSCOPE,
                ELECTRIC_GYROSCOPE, PASSIVE_GYROSCOPE, MINI_BATTERY_GYROSCOPE);
    }

    public static List<DeferredItem<BlockItem>> items() {
        return List.of(GYROSCOPE_ITEM, SLAB_GYROSCOPE_ITEM, INLINE_GYROSCOPE_ITEM, MINI_GYROSCOPE_ITEM,
                ELECTRIC_GYROSCOPE_ITEM, PASSIVE_GYROSCOPE_ITEM, MINI_BATTERY_GYROSCOPE_ITEM);
    }

    public static List<DeferredItem<BlockItem>> allTabItems() {
        return Stream.concat(items().stream(), Stream.of(GYRO_CONTROLLER_ITEM)).toList();
    }

    private static BlockBehaviour.Properties metalProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                .strength(3, 6).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops();
    }

    private static <T extends Block> DeferredBlock<T> block(GyroVariant variant, Function<BlockBehaviour.Properties, T> factory) {
        return BLOCKS.register(variant.id, () -> factory.apply(metalProperties()));
    }

    private static DeferredItem<BlockItem> item(DeferredBlock<? extends Block> block) {
        return ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()) {
            @Override
            public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
                super.appendHoverText(stack, context, tooltip, flag);
                var variant = ((GyroBlock) getBlock()).variant();
                var key = "tooltip." + CreateMoreGyroscopes.MOD_ID + ".gyroscope.";
                tooltip.add(Component.translatable(key + "description." + variant.configKey).withStyle(ChatFormatting.GRAY));
                tooltip.add(Component.translatable(key + "default_power_factor",
                        Math.round(100 * variant.defaultAuthorityMultiplier)).withStyle(ChatFormatting.AQUA));
                if (variant.isKinetic()) {
                    tooltip.add(Component.translatable(key + "power_factor_help").withStyle(ChatFormatting.DARK_GRAY));
                }
            }
        });
    }

    private static BlockEntityType<GyroscopeBlockEntity> entityType() { return GYROSCOPE_ENTITY.get(); }
    private static BlockEntityType<PoweredGyroBlockEntity> poweredEntityType() { return POWERED_GYROSCOPE_ENTITY.get(); }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        DATA_COMPONENTS.register(bus);
        CREATIVE_TABS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) allTabItems().forEach(event::accept);
        });
    }

    private GyroscopeRegistry() {}
}
