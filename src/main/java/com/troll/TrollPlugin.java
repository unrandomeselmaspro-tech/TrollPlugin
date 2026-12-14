package com.troll;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * TrollPlugin - Bromas inofensivas para tu servidor.
 * Uso: /troll <accion> <jugador|*>
 */
public class TrollPlugin extends JavaPlugin implements TabExecutor {

    private final Random rng = new Random();
    private final Map<UUID, List<BukkitTask>> tareas = new HashMap<>();
    private final List<BlockState> bloquesJaula = new ArrayList<>();
    private final Map<String, String> acciones = new LinkedHashMap<>();

    @Override
    public void onEnable() {
        acciones.put("explotar", "Explosion falsa (sin dano)");
        acciones.put("creeper", "Sonido de creeper y boom falso");
        acciones.put("congelar", "Lo deja inmovil 10s");
        acciones.put("lanzar", "Lo lanza al cielo (con caida lenta)");
        acciones.put("girar", "Le gira la camara sin parar");
        acciones.put("fakeop", "Mensaje falso de OP");
        acciones.put("fakeban", "Mensaje falso de ban");
        acciones.put("fakehack", "Simula que lo estan hackeando");
        acciones.put("fakeleave", "Anuncia falsamente que se fue");
        acciones.put("fakejoin", "Anuncia falsamente que entro");
        acciones.put("mezclar", "Mezcla su inventario");
        acciones.put("hotbar", "Cambia su slot de mano al azar");
        acciones.put("soltar", "Suelta el item de su mano");
        acciones.put("nausea", "Pantalla mareada 15s");
        acciones.put("ciego", "Lo deja ciego 8s");
        acciones.put("fantasma", "Invisible 30s");
        acciones.put("levitar", "Levita 4s");
        acciones.put("rayo", "Rayo visual sin dano");
        acciones.put("gallinas", "Lluvia de gallinas");
        acciones.put("vacas", "Lluvia de vacas");
        acciones.put("susto", "Jumpscare con sonido y titulo");
        acciones.put("ruidos", "Sonidos de cueva aterradores");
        acciones.put("jaula", "Jaula de cristal temporal (10s)");
        acciones.put("rickroll", "Link sospechoso en el chat");
        acciones.put("undo", "Cancela todas las bromas activas");

        getCommand("troll").setExecutor(this);
        getCommand("troll").setTabCompleter(this);
        getLogger().info("TrollPlugin activado con " + acciones.size() + " bromas.");
    }

    @Override
    public void onDisable() {
        restaurarJaulas();
        tareas.values().forEach(l -> l.forEach(BukkitTask::cancel));
        tareas.clear();
    }

    // ------------------------------------------------------------------
    // Comando
    // ------------------------------------------------------------------
    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("lista") || args[0].equalsIgnoreCase("help")) {
            msg(sender, "§6§l--- TrollPlugin ---");
            msg(sender, "§eUso: §f/troll <accion> <jugador|*>");
            acciones.forEach((k, v) -> msg(sender, "§a" + k + " §7- " + v));
            return true;
        }

        String accion = args[0].toLowerCase();
        if (!acciones.containsKey(accion)) {
            msg(sender, "§cAccion desconocida. Usa /troll lista");
            return true;
        }
        if (args.length < 2) {
            msg(sender, "§cFalta el jugador. Uso: /troll " + accion + " <jugador|*>");
            return true;
        }

        List<Player> objetivos = new ArrayList<>();
        if (args[1].equals("*")) {
            objetivos.addAll(Bukkit.getOnlinePlayers());
        } else {
            Player p = Bukkit.getPlayerExact(args[1]);
            if (p == null) {
                msg(sender, "§cJugador no encontrado.");
                return true;
            }
            objetivos.add(p);
        }

        int n = 0;
        for (Player p : objetivos) {
            if (p.hasPermission("troll.bypass") && !p.equals(sender)) continue;
            ejecutar(accion, p);
            n++;
        }
        msg(sender, "§aBroma §e" + accion + " §aaplicada a §e" + n + " §ajugador(es).");
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        if (args.length == 1) {
            return acciones.keySet().stream()
                    .filter(s -> s.startsWith(args[0].toLowerCase()))
                    .collect(Collectors.toList());
        }
        if (args.length == 2) {
            List<String> l = Bukkit.getOnlinePlayers().stream().map(Player::getName).collect(Collectors.toList());
            l.add("*");
            return l.stream().filter(s -> s.toLowerCase().startsWith(args[1].toLowerCase())).collect(Collectors.toList());
        }
        return Collections.emptyList();
    }

    // ------------------------------------------------------------------
    // Bromas
    // ------------------------------------------------------------------
    private void ejecutar(String accion, Player p) {
        Location loc = p.getLocation();
        String nombre = p.getName();

        switch (accion) {
            case "explotar" -> explosionFalsa(p);

            case "creeper" -> {
                p.playSound(loc, Sound.ENTITY_CREEPER_PRIMED, 1f, 1f);
                later(p, 30, () -> explosionFalsa(p));
            }

            case "congelar" -> {
                efecto(p, PotionEffectType.SLOWNESS, 200, 255);
                efecto(p, PotionEffectType.JUMP_BOOST, 200, 200);
                titulo(p, "§b¡CONGELADO!", "§7No puedes moverte...", 2000);
                p.playSound(loc, Sound.BLOCK_GLASS_BREAK, 1f, 0.5f);
            }

            case "lanzar" -> {
                efecto(p, PotionEffectType.SLOW_FALLING, 400, 0);
                p.setVelocity(new Vector(0, 2.5, 0));
                p.playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1f, 1f);
            }

            case "girar" -> repetir(p, 0, 1, 80, () -> {
                Location l = p.getLocation();
                p.setRotation(l.getYaw() + 35f, l.getPitch());
            });

            case "fakeop" -> msg(p, "§7§o[Server: Made " + nombre + " a server operator]");

            case "fakeban" -> {
                msg(p, "§c[Server] Has sido baneado permanentemente.");
                later(p, 60, () -> msg(p, "§a[Server] Era broma :)"));
            }

            case "fakehack" -> {
                String[] msgs = {
                        "§2[Hacker] §fConectando a tu IP...",
                        "§2[Hacker] §fAccediendo a tus archivos...",
                        "§2[Hacker] §fDescargando tus mapas de Minecraft...",
                        "§2[Hacker] §fEliminando tu progreso... 100%",
                        "§a[Server] §fTranquilo, era una broma."
                };
                for (int i = 0; i < msgs.length; i++) {
                    final String m = msgs[i];
                    later(p, 40L * (i + 1), () -> msg(p, m));
                }
            }

            case "fakeleave" -> Bukkit.broadcast(c("§e" + nombre + " left the game"));
            case "fakejoin" -> Bukkit.broadcast(c("§e" + nombre + " joined the game"));

            case "mezclar" -> {
                ItemStack[] inv = p.getInventory().getStorageContents();
                List<ItemStack> lista = new ArrayList<>();
                Collections.addAll(lista, inv);
                Collections.shuffle(lista, rng);
                p.getInventory().setStorageContents(lista.toArray(new ItemStack[0]));
                msg(p, "§dAlgo raro paso con tu inventario...");
            }

            case "hotbar" -> repetir(p, 0, 5, 20,
                    () -> p.getInventory().setHeldItemSlot(rng.nextInt(9)));

            case "soltar" -> {
                ItemStack mano = p.getInventory().getItemInMainHand();
                if (mano.getType() != Material.AIR) {
                    p.getWorld().dropItemNaturally(loc, mano.clone());
                    p.getInventory().setItemInMainHand(new ItemStack(Material.AIR));
                    msg(p, "§7Se te resbalo de las manos...");
                }
            }

            case "nausea" -> efecto(p, PotionEffectType.NAUSEA, 300, 1);
            case "ciego" -> efecto(p, PotionEffectType.BLINDNESS, 160, 0);

            case "fantasma" -> {
                efecto(p, PotionEffectType.INVISIBILITY, 600, 0);
                msg(p, "§fAhora eres un fantasma...");
            }

            case "levitar" -> {
                efecto(p, PotionEffectType.LEVITATION, 80, 1);
                efecto(p, PotionEffectType.SLOW_FALLING, 300, 0);
            }

            case "rayo" -> p.getWorld().strikeLightningEffect(loc);

            case "gallinas" -> lluvia(p, EntityType.CHICKEN, 15);
            case "vacas" -> lluvia(p, EntityType.COW, 8);

            case "susto" -> {
                efecto(p, PotionEffectType.DARKNESS, 60, 0);
                titulo(p, "§4§l☠ BOO ☠", "§c¡Detras de ti!", 2000);
                p.playSound(loc, Sound.ENTITY_GHAST_SCREAM, 2f, 0.6f);
                p.playSound(loc, Sound.ENTITY_ENDERMAN_STARE, 2f, 0.8f);
            }

            case "ruidos" -> {
                Sound[] sonidos = {
                        Sound.AMBIENT_CAVE, Sound.ENTITY_CREEPER_HURT, Sound.ENTITY_ZOMBIE_AMBIENT,
                        Sound.ENTITY_SKELETON_AMBIENT, Sound.ENTITY_ENDERMAN_SCREAM,
                        Sound.ENTITY_WARDEN_HEARTBEAT, Sound.BLOCK_WOODEN_DOOR_OPEN
                };
                repetir(p, 0, 20, 12, () -> {
                    Location l = p.getLocation().add(rng.nextInt(7) - 3, 0, rng.nextInt(7) - 3);
                    p.playSound(l, sonidos[rng.nextInt(sonidos.length)], 1f, 0.8f + rng.nextFloat() * 0.4f);
                });
            }

            case "jaula" -> jaula(p);

            case "rickroll" -> {
                p.sendMessage(Component.text("[Haz clic aqui para reclamar tu premio de VIP gratis]",
                        NamedTextColor.YELLOW, TextDecoration.BOLD)
                        .clickEvent(ClickEvent.openUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ")));
            }

            case "undo" -> deshacer(p);
        }
    }

    private void explosionFalsa(Player p) {
        Location l = p.getLocation();
        p.getWorld().spawnParticle(Particle.EXPLOSION_EMITTER, l, 1);
        p.getWorld().playSound(l, Sound.ENTITY_GENERIC_EXPLODE, 2f, 1f);
        p.setVelocity(new Vector(rng.nextDouble() - 0.5, 0.6, rng.nextDouble() - 0.5));
    }

    private void lluvia(Player p, EntityType tipo, int cantidad) {
        List<Entity> spawned = new ArrayList<>();
        for (int i = 0; i < cantidad; i++) {
            Location l = p.getLocation().add(rng.nextInt(7) - 3, 8 + rng.nextInt(4), rng.nextInt(7) - 3);
            spawned.add(p.getWorld().spawnEntity(l, tipo));
        }
        later(p, 200, () -> spawned.forEach(e -> {
            if (e.isValid()) e.remove();
        }));
    }

    private void jaula(Player p) {
        Location base = p.getLocation().getBlock().getLocation();
        List<BlockState> cambiados = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 2; y++) {
                for (int z = -1; z <= 1; z++) {
                    boolean borde = Math.abs(x) == 1 || Math.abs(z) == 1 || y == -1 || y == 2;
                    if (!borde) continue;
                    Block b = base.clone().add(x, y, z).getBlock();
                    if (b.getType() == Material.AIR) {
                        cambiados.add(b.getState());
                        b.setType(Material.GLASS);
                    }
                }
            }
        }
        bloquesJaula.addAll(cambiados);
        msg(p, "§bEstas atrapado...");
        later(p, 200, () -> {
            cambiados.forEach(s -> s.update(true, false));
            bloquesJaula.removeAll(cambiados);
        });
    }

    private void restaurarJaulas() {
        bloquesJaula.forEach(s -> s.update(true, false));
        bloquesJaula.clear();
    }

    private void deshacer(Player p) {
        List<BukkitTask> l = tareas.remove(p.getUniqueId());
        if (l != null) l.forEach(BukkitTask::cancel);
        for (PotionEffect e : new ArrayList<>(p.getActivePotionEffects())) {
            p.removePotionEffect(e.getType());
        }
        restaurarJaulas();
        msg(p, "§aTodas las bromas fueron canceladas.");
    }

    // ------------------------------------------------------------------
    // Utilidades
    // ------------------------------------------------------------------
    private Component c(String legacy) {
        return LegacyComponentSerializer.legacySection().deserialize(legacy);
    }

    private void msg(CommandSender to, String legacy) {
        to.sendMessage(c(legacy));
    }

    private void titulo(Player p, String t, String sub, int stayMs) {
        p.showTitle(Title.title(c(t), c(sub),
                Title.Times.times(Duration.ofMillis(250), Duration.ofMillis(stayMs), Duration.ofMillis(500))));
    }

    private void efecto(Player p, PotionEffectType tipo, int ticks, int amp) {
        p.addPotionEffect(new PotionEffect(tipo, ticks, amp, false, false));
    }

    private void track(Player p, BukkitTask t) {
        tareas.computeIfAbsent(p.getUniqueId(), k -> new ArrayList<>()).add(t);
    }

    private void later(Player p, long ticks, Runnable r) {
        track(p, Bukkit.getScheduler().runTaskLater(this, () -> {
            if (p.isOnline()) r.run();
        }, ticks));
    }

    private void repetir(Player p, long delay, long period, int veces, Runnable r) {
        BukkitTask t = new BukkitRunnable() {
            int n = 0;

            @Override
            public void run() {
                if (!p.isOnline() || n++ >= veces) {
                    cancel();
                    return;
                }
                r.run();
            }
        }.runTaskTimer(this, delay, period);
        track(p, t);
    }
}
