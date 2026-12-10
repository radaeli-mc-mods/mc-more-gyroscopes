package com.radaeli.createmoregyroscopes.gyroscope;

import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * One listening end of a {@link GyroLinkChannel}: the increase or decrease link of a Gyro Controller, joined to
 * Create's Redstone Link network under the frequency pair the player chose.
 */
public final class GyroLinkReceiver implements IRedstoneLinkable {
    private final GyroControllerBlockEntity owner;
    private final GyroLinkConfig.Channel channel;
    private final GyroLinkConfig.Direction direction;
    private boolean registered;

    GyroLinkReceiver(GyroControllerBlockEntity owner, GyroLinkConfig.Channel channel,
                     GyroLinkConfig.Direction direction) {
        this.owner = owner;
        this.channel = channel;
        this.direction = direction;
    }

    public GyroLinkChannel channelType() {
        return channel.type();
    }

    public GyroLinkConfig.Direction direction() {
        return direction;
    }

    boolean isRegistered() {
        return registered;
    }

    void setRegistered(boolean registered) {
        this.registered = registered;
    }

    @Override
    public int getTransmittedStrength() {
        return 0;
    }

    @Override
    public void setReceivedStrength(int power) {
        int before = channel.signal(direction);
        channel.setSignal(direction, power);
        if (before != channel.signal(direction)) {
            owner.onLinkSignalChanged();
        }
    }

    @Override
    public boolean isListening() {
        return true;
    }

    @Override
    public boolean isAlive() {
        Level level = owner.getLevel();
        BlockPos pos = owner.getBlockPos();
        return !owner.isRemoved() && level != null && level.isLoaded(pos)
                && level.getBlockEntity(pos) == owner;
    }

    @Override
    public Couple<Frequency> getNetworkKey() {
        int first = direction.firstSlot();
        return Couple.create(Frequency.of(channel.frequency(first)), Frequency.of(channel.frequency(first + 1)));
    }

    @Override
    public BlockPos getLocation() {
        return owner.getBlockPos();
    }
}
