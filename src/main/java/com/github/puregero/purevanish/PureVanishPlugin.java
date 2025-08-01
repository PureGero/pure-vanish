package com.github.puregero.purevanish;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerPlayerConnection;
import org.bukkit.Bukkit;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffectType;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PureVanishPlugin extends JavaPlugin implements Listener {

    private final Set<UUID> vanishedPlayers = ConcurrentHashMap.newKeySet();

    @Override
    public void onEnable() {
        new VanishCommand(this);

        Bukkit.getPluginManager().registerEvents(this, this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            this.addInterceptor(player);
        }
    }

    @Override
    public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.removeIntercepter(player);
        }
    }

    private void removeIntercepter(Player player) {
        if (((CraftPlayer) player).getHandle().connection.connection.channel.pipeline().get("purevanish") != null) {
            ((CraftPlayer) player).getHandle().connection.connection.channel.pipeline().remove("purevanish");
        }
    }

    private void addInterceptor(Player player) {
        this.removeIntercepter(player);
        ((CraftPlayer) player).getHandle().connection.connection.channel.pipeline().addBefore("packet_handler", "purevanish", new PureVanishPacketIntercepter(this, player));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        this.addInterceptor(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        if (this.isVanished(event.getPlayer().getUniqueId())) {
            this.vanishedPlayers.remove(event.getPlayer().getUniqueId());
            event.getPlayer().removePotionEffect(PotionEffectType.INVISIBILITY);
            event.getPlayer().removePotionEffect(PotionEffectType.GLOWING);
        }
    }

    public boolean isVanished(UUID uuid) {
        return vanishedPlayers.contains(uuid);
    }

    public boolean toggleVanish(Player player) {
        if (!vanishedPlayers.remove(player.getUniqueId())) {
            vanishedPlayers.add(player.getUniqueId());
            return true;
        }
        return false;
    }

    public void refreshPlayer(ServerPlayer serverPlayer) {
        if (serverPlayer.tracker != null) {
            for (ServerPlayerConnection conn : serverPlayer.tracker.seenBy.toArray(ServerPlayerConnection[]::new)) {
                serverPlayer.tracker.removePlayer(conn.getPlayer());
            }
        }
    }

}
