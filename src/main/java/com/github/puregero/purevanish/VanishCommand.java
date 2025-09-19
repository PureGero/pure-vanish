package com.github.puregero.purevanish;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public class VanishCommand implements CommandExecutor {
    private final PureVanishPlugin plugin;

    public VanishCommand(PureVanishPlugin plugin) {
        this.plugin = plugin;
        Objects.requireNonNull(plugin.getCommand("vanish")).setExecutor(this);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        Player player = (Player) sender;
        if (this.plugin.toggleVanish(player)) {
            player.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, true, false));
            player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, PotionEffect.INFINITE_DURATION, 0, true, false));
            sender.sendMessage(Component.text("You are now vanished!").color(NamedTextColor.GREEN));
        } else {
            player.removePotionEffect(PotionEffectType.INVISIBILITY);
            player.removePotionEffect(PotionEffectType.GLOWING);
            sender.sendMessage(Component.text("You are no longer vanished").color(NamedTextColor.RED));
        }

        this.plugin.refreshPlayer(((CraftPlayer) player).getHandle());

        return true;
    }
}
