package ink.magma.zthlobby;

import net.william278.huskhomes.api.HuskHomesAPI;
import net.william278.huskhomes.user.OnlineUser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

import java.util.Optional;

public final class NewPlayerSpawnListener implements Listener {

    private final ZthLobby plugin;
    private HuskHomesAPI huskHomesAPI;

    public NewPlayerSpawnListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (player.hasPlayedBefore() || !plugin.getConfig().getBoolean("new_player_spawn.enabled", true)) {
            return;
        }

        String warpName = plugin.getConfig().getString("new_player_spawn.warp_name", "lobby-new-player");
        long delayTicks = Math.max(0L, plugin.getConfig().getLong("new_player_spawn.delay_ticks", 20L));

        Bukkit.getScheduler().runTaskLater(plugin, () -> teleportNewPlayer(player, warpName), delayTicks);
    }

    private void teleportNewPlayer(Player player, String warpName) {
        if (!player.isOnline()) {
            return;
        }

        Optional<HuskHomesAPI> api = getHuskHomes();
        if (api.isEmpty()) {
            plugin.getLogger().warning("HuskHomes not found; teleporting new player to world spawn.");
            teleportToWorldSpawn(player);
            return;
        }

        HuskHomesAPI huskHomes = api.get();
        OnlineUser user = huskHomes.adaptUser(player);

        huskHomes.getWarp(warpName).whenComplete((warp, throwable) -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            if (throwable != null) {
                plugin.getLogger().warning("Failed to get HuskHomes warp '" + warpName
                        + "'; teleporting new player to world spawn.");
                teleportToWorldSpawn(player);
                return;
            }

            if (warp.isEmpty()) {
                plugin.getLogger().warning("HuskHomes warp '" + warpName
                        + "' not found; teleporting new player to world spawn.");
                teleportToWorldSpawn(player);
                return;
            }

            huskHomes.teleportBuilder(user)
                    .target(warp.get())
                    .toTimedTeleport()
                    .execute();
        }));
    }

    private Optional<HuskHomesAPI> getHuskHomes() {
        if (huskHomesAPI != null) {
            return Optional.of(huskHomesAPI);
        }

        Plugin huskHomesPlugin = Bukkit.getPluginManager().getPlugin("HuskHomes");
        if (huskHomesPlugin == null || !huskHomesPlugin.isEnabled()) {
            return Optional.empty();
        }

        huskHomesAPI = HuskHomesAPI.getInstance();
        return Optional.of(huskHomesAPI);
    }

    private void teleportToWorldSpawn(Player player) {
        player.teleport(player.getWorld().getSpawnLocation());
    }
}
