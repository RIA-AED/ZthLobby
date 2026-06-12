package ink.magma.zthlobby;

import net.william278.huskhomes.api.HuskHomesAPI;
import net.william278.huskhomes.position.Warp;
import net.william278.huskhomes.user.OnlineUser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerLoginEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;
import org.spigotmc.event.player.PlayerSpawnLocationEvent;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class NewPlayerSpawnListener implements Listener {

    private final ZthLobby plugin;
    private HuskHomesAPI huskHomesAPI;

    public NewPlayerSpawnListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerLogin(PlayerLoginEvent event) {
        newPlayerHandle(event.getPlayer());
    }

    @EventHandler
    public void onPlayerSpawn(PlayerSpawnLocationEvent event) {
        newPlayerHandle(event.getPlayer());
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        newPlayerHandle(event.getPlayer());
    }

    @EventHandler
    public void onPlayerSpawnCommand(PlayerCommandPreprocessEvent event) {
        if (!List.of("/spawn", "/cmi spawn").contains(event.getMessage())) {
            return;
        }

        if (newPlayerHandle(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    public boolean newPlayerHandle(Player player) {
        if (player.hasPermission("zth.rules.agreed")) {
            return false;
        }

        String warpName = plugin.getConfig().getString("new_player_spawn.warp_name", "lobby-new-player");
        Optional<HuskHomesAPI> api = getHuskHomes();
        if (api.isEmpty()) {
            plugin.getLogger().warning("HuskHomes not found; skipping new player warp handling.");
            player.setFlying(false);
            return true;
        }

        HuskHomesAPI huskHomes = api.get();
        CompletableFuture<Optional<Warp>> getWarp = huskHomes.getWarp(warpName);
        getWarp.thenAccept(result -> result.ifPresent(warp -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            OnlineUser onlineUser = huskHomes.adaptUser(player);
            huskHomes.teleportBuilder(onlineUser)
                    .target(warp)
                    .toTimedTeleport()
                    .execute();
        })));

        player.setFlying(false);
        return true;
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

}
