package com.github.puregero.purevanish;

import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPromise;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.StreamSupport;

public class PureVanishPacketIntercepter extends ChannelDuplexHandler {

    private final PureVanishPlugin plugin;
    private final Player player;

    public PureVanishPacketIntercepter(PureVanishPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
    }

    private boolean filterPacket(ChannelHandlerContext ctx, Object msg) {
        if (msg instanceof ClientboundAddEntityPacket addEntityPacket) {
            if (this.plugin.isVanished(addEntityPacket.getUUID()) && !this.player.hasPermission("purevanish.seevanished")) {
                return false;
            }
        }

        return true;
    }

    @Override
    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
        if (msg instanceof ClientboundBundlePacket bundlePacket) {
            Set<Object> packetsToRemove = new HashSet<>();
            bundlePacket.subPackets().forEach(subPacket -> {
                if (!filterPacket(ctx, subPacket)) {
                    packetsToRemove.add(subPacket);
                }
            });

            if (!packetsToRemove.isEmpty()) {
                msg = new ClientboundBundlePacket(StreamSupport.stream(bundlePacket.subPackets().spliterator(), false).filter(subPacket -> !packetsToRemove.contains(subPacket)).toList());
            }
        } else if (!filterPacket(ctx, msg)) {
            return;
        }

        super.write(ctx, msg, promise);
    }
}
