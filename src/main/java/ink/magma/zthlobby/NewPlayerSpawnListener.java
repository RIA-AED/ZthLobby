package ink.magma.zthlobby;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.plugin.Plugin;

import java.util.List;

public final class NewPlayerSpawnListener implements Listener {

    private final ZthLobby plugin;
    private HuskHomesWarpTeleporter teleporter;

    public NewPlayerSpawnListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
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
        HuskHomesWarpTeleporter handler = getTeleporter();
        if (handler == null) {
            plugin.getLogger().warning("HuskHomes not found; skipping new player warp handling.");
            player.setFlying(false);
            return true;
        }

        handler.teleportToWarp(player, warpName);

        player.setFlying(false);
        return true;
    }

    private HuskHomesWarpTeleporter getTeleporter() {
        if (teleporter != null) {
            return teleporter;
        }

        Plugin huskHomesPlugin = Bukkit.getPluginManager().getPlugin("HuskHomes");
        if (huskHomesPlugin == null || !huskHomesPlugin.isEnabled()) {
            return null;
        }

        teleporter = new HuskHomesWarpTeleporter(plugin);
        return teleporter;
    }

}
