package ink.magma.zthlobby;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class WorldProtectionListener implements Listener {

    private static final String BYPASS_PERMISSION = "zthlobby.bypass.worldsettings";
    private static final long VOID_TELEPORT_COOLDOWN_MS = 1000L;

    private final ZthLobby plugin;
    private final Map<UUID, Long> voidTeleportCooldowns = new HashMap<>();

    public WorldProtectionListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || shouldBypass(player)) {
            return;
        }

        boolean cancel = switch (event.getCause()) {
            case FALL -> getBoolean("disable_fall_damage");
            case FIRE, FIRE_TICK, LAVA -> getBoolean("disable_fire_damage");
            case DROWNING -> getBoolean("disable_drowning");
            case VOID -> {
                boolean disableVoidDeath = getBoolean("disable_void_death");
                if (disableVoidDeath) {
                    teleportOutOfVoid(player);
                }
                yield disableVoidDeath;
            }
            default -> false;
        };

        if (cancel) {
            event.setCancelled(true);
        }
    }

    private void teleportOutOfVoid(Player player) {
        UUID playerId = player.getUniqueId();
        long now = System.currentTimeMillis();
        Long lastTeleport = voidTeleportCooldowns.get(playerId);
        if (lastTeleport != null && now - lastTeleport < VOID_TELEPORT_COOLDOWN_MS) {
            return;
        }

        voidTeleportCooldowns.put(playerId, now);
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            player.setVelocity(new Vector(0, 0, 0));
            player.setFallDistance(0);
            player.teleport(player.getWorld().getSpawnLocation());
        });
    }

    @EventHandler(ignoreCancelled = true)
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player) || shouldBypass(player)) {
            return;
        }

        if (getBoolean("disable_hunger_loss")) {
            event.setCancelled(true);
            player.setFoodLevel(20);
            player.setSaturation(Math.max(player.getSaturation(), 5.0f));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (!shouldBypass(player) && getBoolean("disable_death_message")) {
            event.setDeathMessage(null);
        }
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        voidTeleportCooldowns.remove(event.getPlayer().getUniqueId());
    }

    private boolean shouldBypass(Player player) {
        return player.hasPermission(BYPASS_PERMISSION)
                || plugin.getConfig().getStringList("disabled-worlds").contains(player.getWorld().getName());
    }

    private boolean getBoolean(String key) {
        return plugin.getConfig().getBoolean("world_settings." + key, true);
    }
}
