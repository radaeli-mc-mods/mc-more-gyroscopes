package com.radaeli.createmoregyroscopes.gyroscope;

import com.radaeli.createmoregyroscopes.GyroscopeConfig;
import com.radaeli.createmoregyroscopes.GyroscopeRegistry;
import com.radaeli.createmoregyroscopes.neoforge.CreateMoreGyroscopes;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/** BlockItem for the Mini Battery Gyroscope with a persistent FE charge bar and tooltip. */
public class MiniBatteryGyroscopeItem extends BlockItem {
    public static final int COLOR_HIGH = 0x8CC084;
    public static final int COLOR_MID = 0xF7CB6C;
    public static final int COLOR_LOW = 0xE5534B;

    public MiniBatteryGyroscopeItem(Block block, Item.Properties properties) {
        super(block, properties);
    }

    public static int storedEnergy(ItemStack stack) {
        int raw = stack.getOrDefault(GyroscopeRegistry.GYROSCOPE_ENERGY.get(), 0);
        return Math.clamp(raw, 0, GyroscopeConfig.miniBatteryCapacity());
    }

    public static void setStoredEnergy(ItemStack stack, int energy) {
        int clamped = Math.clamp(energy, 0, GyroscopeConfig.miniBatteryCapacity());
        if (clamped <= 0) {
            stack.remove(GyroscopeRegistry.GYROSCOPE_ENERGY.get());
        } else {
            stack.set(GyroscopeRegistry.GYROSCOPE_ENERGY.get(), clamped);
        }
    }

    public static float chargeFraction(ItemStack stack) {
        int cap = GyroscopeConfig.miniBatteryCapacity();
        return cap <= 0 ? 0.0F : Math.clamp(storedEnergy(stack) / (float) cap, 0.0F, 1.0F);
    }

    public static int barColorForFraction(float fraction) {
        if (fraction <= 0.20F) return COLOR_LOW;
        if (fraction <= 0.55F) return COLOR_MID;
        return COLOR_HIGH;
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.clamp(Math.round(chargeFraction(stack) * 13.0F), 0, 13);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return barColorForFraction(chargeFraction(stack));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        var variant = GyroVariant.MINI_BATTERY;
        var key = "tooltip." + CreateMoreGyroscopes.MOD_ID + ".gyroscope.";
        tooltip.add(Component.translatable(key + "description." + variant.configKey).withStyle(ChatFormatting.GRAY));
        int stored = storedEnergy(stack);
        int cap = GyroscopeConfig.miniBatteryCapacity();
        int pct = cap <= 0 ? 0 : Math.round(stored * 100.0F / cap);
        ChatFormatting chargeColor = pct <= 20 ? ChatFormatting.RED : pct <= 55 ? ChatFormatting.YELLOW : ChatFormatting.GREEN;
        NumberFormat fmt = NumberFormat.getIntegerInstance(Locale.ROOT);
        tooltip.add(Component.translatable(key + "battery", pct, fmt.format(stored), fmt.format(cap)).withStyle(chargeColor));
        tooltip.add(Component.translatable(key + "default_power_factor",
                Math.round(100 * variant.defaultAuthorityMultiplier)).withStyle(ChatFormatting.AQUA));
    }
}
