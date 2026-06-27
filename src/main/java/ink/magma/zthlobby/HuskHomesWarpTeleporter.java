package ink.magma.zthlobby;

import net.william278.huskhomes.api.HuskHomesAPI;
import net.william278.huskhomes.position.Warp;
import net.william278.huskhomes.user.OnlineUser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

public final class HuskHomesWarpTeleporter {

    private final ZthLobby plugin;
    private final HuskHomesAPI huskHomesAPI;

    public HuskHomesWarpTeleporter(ZthLobby plugin) {
        this.plugin = plugin;
        this.huskHomesAPI = HuskHomesAPI.getInstance();
    }

    public void teleportToWarp(Player player, String warpName) {
        CompletableFuture<Optional<Warp>> getWarp = huskHomesAPI.getWarp(warpName);
        getWarp.thenAccept(result -> result.ifPresent(warp -> Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline()) {
                return;
            }

            OnlineUser onlineUser = huskHomesAPI.adaptUser(player);
            huskHomesAPI.teleportBuilder(onlineUser)
                    .target(warp)
                    .toTimedTeleport()
                    .execute();
        })));
    }
}
