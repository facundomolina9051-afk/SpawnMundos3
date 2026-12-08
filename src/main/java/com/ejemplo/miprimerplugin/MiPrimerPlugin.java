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

    private String obtenerGrupoMundo(World world) {
        String nombre = world.getName();
        FileConfiguration config = getConfig();

        if (config.contains("juntados." + nombre)) {
            return config.getString("juntados." + nombre);
        }

        return nombre.replace("_nether", "")
                     .replace("_the_end", "")
                     .replace("_end", "");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String cmdName = command.getName().toLowerCase();

        if (cmdName.equals("miprimerplugin")) {
            if (!sender.hasPermission("miprimerplugin.reload")) {
                sender.sendMessage(ChatColor.RED + "No tienes permiso para usar este comando.");
                return true;
            }

            if (args.length == 1 && args[0].equalsIgnoreCase("reload")) {
                reloadConfig();
                sender.sendMessage(ChatColor.GREEN + "¡Configuración de MiPrimerPlugin recargada correctamente!");
                return true;
            }

            sender.sendMessage(ChatColor.RED + "Uso correcto: /" + label + " reload");
            return true;
        }

        if (cmdName.equals("jt")) {
            if (!sender.hasPermission("miprimerplugin.jt")) {
                sender.sendMessage(ChatColor.RED + "No tienes permiso para usar este comando.");
                return true;
            }

            if (args.length != 2) {
                sender.sendMessage(ChatColor.RED + "Uso correcto: /jt <mundo_origen> <mundo_destino>");
                sender.sendMessage(ChatColor.GRAY + "Ejemplo: /jt survival_end survival");
                return true;
            }

            String mundoOrigen = args[0];
            String mundoDestino = args[1];

            FileConfiguration config = getConfig();
            config.set("juntados." + mundoOrigen, mundoDestino);
            saveConfig();

            sender.sendMessage(ChatColor.GREEN + "¡Listo! Ahora cuando uses /spawn en " + ChatColor.YELLOW + mundoOrigen + ChatColor.GREEN + " te llevará al spawn de " + ChatColor.YELLOW + mundoDestino + ChatColor.GREEN + ".");
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage("Solo los jugadores pueden usar este comando.");
            return true;
        }

        String grupo = obtenerGrupoMundo(player.getWorld());
        String ruta = "spawns." + grupo;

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
            config.set(ruta + ".world", loc.getWorld().getName());
            config.set(ruta + ".x", loc.getX());
            config.set(ruta + ".y", loc.getY());
            config.set(ruta + ".z", loc.getZ());
            config.set(ruta + ".yaw", loc.getYaw());
            config.set(ruta + ".pitch", loc.getPitch());
            saveConfig();

            player.sendMessage(ChatColor.GREEN + "Spawn guardado para " + ChatColor.YELLOW + grupo + ChatColor.GREEN + " en el mundo " + ChatColor.YELLOW + loc.getWorld().getName() + ChatColor.GREEN + ".");
            return true;
        }

        if (cmdName.equals("spawn")) {
            FileConfiguration config = getConfig();
            String worldName = config.getString(ruta + ".world");

            if (worldName == null) {
                player.sendMessage(ChatColor.RED + "Todavía no se ha configurado un spawn para " + ChatColor.YELLOW + grupo + ChatColor.RED + ".");
                return true;
            }

            World world = Bukkit.getWorld(worldName);
            if (world == null) {
                player.sendMessage(ChatColor.RED + "El mundo del spawn (" + worldName + ") no está cargado o no existe.");
                return true;
            }

            Location spawnLoc = new Location(
                    world,
                    config.getDouble(ruta + ".x"),
                    config.getDouble(ruta + ".y"),
                    config.getDouble(ruta + ".z"),
                    (float) config.getDouble(ruta + ".yaw"),
                    (float) config.getDouble(ruta + ".pitch")
            );

            player.teleport(spawnLoc);
            player.sendMessage(ChatColor.GREEN + "¡Teletransportado al spawn de " + ChatColor.YELLOW + grupo + ChatColor.GREEN + "!");
            return true;
        }

        if (cmdName.equals("delspawn")) {
            if (!player.hasPermission("miprimerplugin.delspawn")) {
                player.sendMessage(ChatColor.RED + "No tienes permiso para usar este comando.");
                return true;
            }

            FileConfiguration config = getConfig();
            if (!config.contains(ruta)) {
                player.sendMessage(ChatColor.RED + "No hay ningún spawn guardado para " + ChatColor.YELLOW + grupo + ChatColor.RED + ".");
                return true;
            }

            config.set(ruta, null);
            saveConfig();
            player.sendMessage(ChatColor.YELLOW + "El spawn de " + ChatColor.GREEN + grupo + ChatColor.YELLOW + " ha sido eliminado.");
            return true;
        }

        return false;
    }
}
