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

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class PureVanishPlugin extends JavaPlugin implements Listener {

    private final Set<UUID> vanishedPlayers = ConcurrentHashMap.newKeySet();

    @Override
    public void onEnable() {
        new VanishCommand(this);

        this.loadVanishList();

        Bukkit.getPluginManager().registerEvents(this, this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            this.addInterceptor(player);
        }

        Bukkit.getAsyncScheduler().runAtFixedRate(this, t -> this.saveVanishList(), 5, 5, TimeUnit.MINUTES);
    }

    @Override
    public void onDisable() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            this.removeIntercepter(player);
        }

        this.saveVanishList();
    }

    private Path getVanishFilePath() {
        return this.getDataFolder().toPath().resolve("vanished.csv");
    }

    private void loadVanishList() {
        Path path = this.getVanishFilePath();
        if (!Files.exists(path)) {
            Path oldPath = path.resolveSibling(path.getFileName() + ".old");
            if (Files.exists(oldPath)) {
                path = oldPath;
            }
        }
        try (BufferedReader lineReader = Files.newBufferedReader(path)) {
            String line;
            while ((line = lineReader.readLine()) != null) {
                try {
                    if (line.isBlank()) continue;
                    this.vanishedPlayers.add(UUID.fromString(line));
                } catch (Exception e) {
                    this.getLogger().warning("Could not parse UUID: " + line);
                    e.printStackTrace();
                }
            }
        } catch (FileNotFoundException e) {
            // Ignore
        } catch (IOException e) {
            this.getLogger().severe("Could not load vanish list!");
            e.printStackTrace();
        }
    }

    private void saveVanishList() {
        try {
            Files.createDirectories(this.getDataFolder().toPath());
            Path path = this.getVanishFilePath();
            Path oldPath = path.resolveSibling(path.getFileName() + ".old");
            Path newPath = path.resolveSibling(path.getFileName() + ".new." + (System.currentTimeMillis() ^ Thread.currentThread().threadId()));
            try (BufferedWriter lineWriter = Files.newBufferedWriter(newPath)) {
                for (UUID uuid : this.vanishedPlayers) {
                    lineWriter.write(uuid.toString());
                    lineWriter.newLine();
                }
            }
            if (Files.exists(path)) Files.move(path, oldPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            Files.move(newPath, path, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
            if (Files.exists(oldPath)) Files.delete(oldPath);
        } catch (IOException e) {
            this.getLogger().severe("Could not save vanish list!");
            e.printStackTrace();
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

//    @EventHandler
//    public void onQuit(PlayerQuitEvent event) {
//        if (this.isVanished(event.getPlayer().getUniqueId())) {
//            this.vanishedPlayers.remove(event.getPlayer().getUniqueId());
//            event.getPlayer().removePotionEffect(PotionEffectType.INVISIBILITY);
//            event.getPlayer().removePotionEffect(PotionEffectType.GLOWING);
//        }
//    }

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
