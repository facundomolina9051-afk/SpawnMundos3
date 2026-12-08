package com.ejemplo.miprimerplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;

public class MiPrimerPlugin extends JavaPlugin implements Listener {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        actualizarVisibilidadTodos();
        getLogger().info("MiPrimerPlugin activado con separador de mundos.");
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

    private void actualizarVisibilidadTodos() {
        for (Player p1 : Bukkit.getOnlinePlayers()) {
            String grupo1 = obtenerGrupoMundo(p1.getWorld());
            for (Player p2 : Bukkit.getOnlinePlayers()) {
                if (p1.equals(p2)) continue;
                String grupo2 = obtenerGrupoMundo(p2.getWorld());
                if (grupo1.equals(grupo2)) {
                    p1.showPlayer(this, p2);
                } else {
                    p1.hidePlayer(this, p2);
                }
            }
        }
    }

    @EventHandler
    public void alEntrar(PlayerJoinEvent event) {
        Player jugador = event.getPlayer();
        String grupo = obtenerGrupoMundo(jugador.getWorld());
        String mensajeEntrada = event.getJoinMessage();

        event.setJoinMessage(null);
        if (mensajeEntrada != null && !mensajeEntrada.isEmpty()) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (obtenerGrupoMundo(online.getWorld()).equals(grupo)) {
                    online.sendMessage(mensajeEntrada);
                }
            }
        }

        Bukkit.getScheduler().runTaskLater(this, this::actualizarVisibilidadTodos, 1L);
    }

    @EventHandler
    public void alSalir(PlayerQuitEvent event) {
        Player jugador = event.getPlayer();
        String grupo = obtenerGrupoMundo(jugador.getWorld());
        String mensajeSalida = event.getQuitMessage();

        event.setQuitMessage(null);
        if (mensajeSalida != null && !mensajeSalida.isEmpty()) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (!online.equals(jugador) && obtenerGrupoMundo(online.getWorld()).equals(grupo)) {
                    online.sendMessage(mensajeSalida);
                }
            }
        }
    }

    @EventHandler
    public void alCambiarMundo(PlayerChangedWorldEvent event) {
        actualizarVisibilidadTodos();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void alChatear(AsyncPlayerChatEvent event) {
        String grupoEmisor = obtenerGrupoMundo(event.getPlayer().getWorld());
        event.getRecipients().removeIf(receptor ->
                !obtenerGrupoMundo(receptor.getWorld()).equals(grupoEmisor)
        );
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void alMorir(PlayerDeathEvent event) {
        Player muerto = event.getEntity();
        String grupo = obtenerGrupoMundo(muerto.getWorld());
        FileConfiguration config = getConfig();

        String rutaMuertes = "stats." + grupo + "." + muerto.getUniqueId() + ".muertes";
        config.set(rutaMuertes, config.getInt(rutaMuertes, 0) + 1);

        Player asesino = muerto.getKiller();
        if (asesino != null && !asesino.equals(muerto)) {
            String rutaKills = "stats." + grupo + "." + asesino.getUniqueId() + ".kills";
            config.set(rutaKills, config.getInt(rutaKills, 0) + 1);
        }
        saveConfig();

        String mensajeMuerte = event.getDeathMessage();
        event.setDeathMessage(null);
        if (mensajeMuerte != null && !mensajeMuerte.isEmpty()) {
            for (Player online : Bukkit.getOnlinePlayers()) {
                if (obtenerGrupoMundo(online.getWorld()).equals(grupo)) {
                    online.sendMessage(mensajeMuerte);
                }
            }
        }
    }

    @EventHandler
    public void alLogro(PlayerAdvancementDoneEvent event) {
        if (event.message() == null) return;
        String grupo = obtenerGrupoMundo(event.getPlayer().getWorld());
        var mensaje = event.message();
        event.message(null);

        for (Player online : Bukkit.getOnlinePlayers()) {
            if (obtenerGrupoMundo(online.getWorld()).equals(grupo)) {
                online.sendMessage(mensaje);
            }
        }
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
                actualizarVisibilidadTodos();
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
            actualizarVisibilidadTodos();

            sender.sendMessage(ChatColor.GREEN + "¡Listo! " + ChatColor.YELLOW + mundoOrigen + ChatColor.GREEN + " ahora comparte spawn, chat, tab, kills y muertes con " + ChatColor.YELLOW + mundoDestino + ChatColor.GREEN + ".");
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
