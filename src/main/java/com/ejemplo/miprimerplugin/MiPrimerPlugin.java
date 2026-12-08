package com.ejemplo.miprimerplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public class MiPrimerPlugin extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getLogger().info("MiPrimerPlugin activado.");
    }

    @Override
    public void onDisable() {
        getLogger().info("MiPrimerPlugin desactivado.");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Solo los jugadores pueden usar este comando.");
            return true;
        }

        String cmdName = command.getName().toLowerCase();

        if (cmdName.equals("setspawn")) {
            if (!player.hasPermission("miprimerplugin.setspawn")) {
                player.sendMessage(ChatColor.RED + "No tienes permiso para usar este comando.");
                return true;
            }

            Location loc = player.getLocation();
            if (loc.getWorld() == null) {
                player.sendMessage(ChatColor.RED + "Error al obtener el mundo actual.");
                return true;
            }

            FileConfiguration config = getConfig();
            config.set("spawn.world", loc.getWorld().getName());
            config.set("spawn.x", loc.getX());
            config.set("spawn.y", loc.getY());
            config.set("spawn.z", loc.getZ());
            config.set("spawn.yaw", loc.getYaw());
            config.set("spawn.pitch", loc.getPitch());
            saveConfig();

            player.sendMessage(ChatColor.GREEN + "Spawn guardado en el mundo " + ChatColor.YELLOW + loc.getWorld().getName() + ChatColor.GREEN + ".");
            return true;
        }

        if (cmdName.equals("spawn")) {
            FileConfiguration config = getConfig();
            String worldName = config.getString("spawn.world");

            if (worldName == null) {
                player.sendMessage(ChatColor.RED + "Todavía no se ha configurado un spawn.");
                return true;
            }

            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                player.sendMessage(ChatColor.RED + "El mundo del spawn no está cargado o no existe.");
                return true;
            }

            Location spawnLoc = new Location(
                    world,
                    config.getDouble("spawn.x"),
                    config.getDouble("spawn.y"),
                    config.getDouble("spawn.z"),
                    (float) config.getDouble("spawn.yaw"),
                    (float) config.getDouble("spawn.pitch")
            );

            player.teleport(spawnLoc);
            player.sendMessage(ChatColor.GREEN + "¡Teletransportado al spawn!");
            return true;
        }

        return false;
    }
}
