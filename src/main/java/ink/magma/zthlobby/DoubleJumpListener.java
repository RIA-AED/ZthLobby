package ink.magma.zthlobby;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DoubleJumpListener implements Listener {

    private static final String BYPASS_PERMISSION = "zthlobby.bypass.doublejump";

    private final ZthLobby plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public DoubleJumpListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (shouldHandle(player)) {
            player.setAllowFlight(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!shouldHandle(player)) {
            return;
        }

        if (player.isOnGround() || hasGroundNearby(player.getLocation())) {
            player.setAllowFlight(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();

        if (!shouldHandle(player) || !event.isFlying()) {
            return;
        }

        event.setCancelled(true);
        player.setFlying(false);

        if (!hasGroundNearby(player.getLocation()) || isCoolingDown(player)) {
            return;
        }

        double power = plugin.getConfig().getDouble("double_jump.launch_power", 2.0);
        double powerY = plugin.getConfig().getDouble("double_jump.launch_power_y", 1.3);

        Vector direction = player.getLocation().getDirection().clone();
        direction.setY(0);
        if (direction.lengthSquared() > 0) {
            direction.normalize().multiply(power);
        }
        direction.setY(powerY);

        player.setVelocity(direction);
        rememberJump(player);
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    private boolean shouldHandle(Player player) {
        if (!plugin.getConfig().getBoolean("double_jump.enabled", true)) {
            return false;
        }

        if (player.getGameMode() == GameMode.CREATIVE || player.getGameMode() == GameMode.SPECTATOR) {
            return false;
        }

        if (player.hasPermission(BYPASS_PERMISSION)) {
            return false;
        }

        return !isDisabledWorld(player.getWorld().getName());
    }

    private boolean isDisabledWorld(String worldName) {
        return plugin.getConfig().getStringList("disabled-worlds").contains(worldName);
    }

    private boolean hasGroundNearby(Location location) {
        Location check = location.clone();
        for (int y = 1; y <= 2; y++) {
            check.subtract(0, 1, 0);
            Material type = check.getBlock().getType();
            if (type.isSolid() || type == Material.WATER) {
                return true;
            }
        }
        return false;
    }

    private boolean isCoolingDown(Player player) {
        long cooldownMillis = plugin.getConfig().getLong("double_jump.cooldown", 0) * 1000L;
        if (cooldownMillis <= 0) {
            return false;
        }

        Long lastJump = cooldowns.get(player.getUniqueId());
        return lastJump != null && System.currentTimeMillis() - lastJump < cooldownMillis;
    }

    private void rememberJump(Player player) {
        if (plugin.getConfig().getLong("double_jump.cooldown", 0) > 0) {
            cooldowns.put(player.getUniqueId(), System.currentTimeMillis());
        }
    }
}
