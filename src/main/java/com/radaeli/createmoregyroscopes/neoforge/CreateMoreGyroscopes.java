package com.radaeli.createmoregyroscopes.neoforge;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.gyroscope.GyroBlock;
import com.radaeli.createmoregyroscopes.gyroscope.GyroscopeController;
import com.radaeli.createmoregyroscopes.network.GyroscopeNetwork;
import com.simibubi.create.api.stress.BlockStressValues;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** NeoForge entry point for Create Aeronautics: More Gyroscopes. */
@Mod(CreateMoreGyroscopes.MOD_ID)
public final class CreateMoreGyroscopes {
    public static final String MOD_ID = "create_more_gyroscopes";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public CreateMoreGyroscopes(IEventBus bus, ModContainer container) {
        GyroscopeRegistry.register(bus);
        bus.addListener(GyroscopeNetwork::registerPayloads);
        bus.addListener(this::registerCapabilities);
        container.registerConfig(ModConfig.Type.COMMON, GyroscopeConfig.SPEC);
        bus.addListener((ModConfigEvent event) -> {
            if (event.getConfig().getSpec() == GyroscopeConfig.SPEC) GyroscopeConfig.reload();
        });
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> GyroscopeRegistry.kineticBlocks().forEach(block -> {
            var variant = ((GyroBlock) block.get()).variant();
            BlockStressValues.IMPACTS.register(block.get(), variant::stressImpact);
        })));
        NeoForge.EVENT_BUS.register(GyroscopeController.class);
        LOGGER.info("{} initialized on NeoForge", MOD_ID);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                GyroscopeRegistry.POWERED_GYROSCOPE_ENTITY.get(),
                (be, side) -> be.energyStorage(side)
        );
    }
}
