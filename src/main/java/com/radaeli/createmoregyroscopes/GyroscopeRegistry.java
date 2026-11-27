package com.radaeli.createmoregyroscopes;

import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeBlock;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeBlockEntity;
import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class GyroscopeRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateMoreGyroscopes.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateMoreGyroscopes.MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateMoreGyroscopes.MOD_ID);
    public static final net.neoforged.neoforge.registries.DeferredBlock<GyroscopeBlock> GYROSCOPE = BLOCKS.register("placeholder_gyroscope",
            () -> new GyroscopeBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3, 6).sound(SoundType.METAL).noOcclusion().requiresCorrectToolForDrops()));
    public static final net.neoforged.neoforge.registries.DeferredItem<BlockItem> GYROSCOPE_ITEM = ITEMS.register("placeholder_gyroscope",
            () -> new BlockItem(GYROSCOPE.get(), new Item.Properties()));
    public static final java.util.function.Supplier<BlockEntityType<GyroscopeBlockEntity>> GYROSCOPE_ENTITY = ENTITIES.register("gyroscope",
            () -> BlockEntityType.Builder.of((pos, state) -> new GyroscopeBlockEntity(entityType(), pos, state), GYROSCOPE.get()).build(null));
    private static BlockEntityType<GyroscopeBlockEntity> entityType() { return GYROSCOPE_ENTITY.get(); }
    public static void register(IEventBus bus) {
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(GYROSCOPE_ITEM);
        });
    }
    private GyroscopeRegistry() {}
}
