package ink.magma.zthlobby;

import com.destroystokyo.paper.event.block.AnvilDamagedEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.ParsingException;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public final class AnvilRespawnListener implements Listener {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final ZthLobby plugin;

    public AnvilRespawnListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onAnvilDamaged(AnvilDamagedEvent event) {
        if (!plugin.getConfig().getBoolean("anvil_respawn.enabled", true) || !event.isBreaking()) {
            return;
        }

        Location location = event.getInventory().getLocation();
        if (location == null
                || plugin.getConfig().getStringList("disabled-worlds").contains(location.getWorld().getName())) {
            return;
        }

        BlockFace facing = location.getBlock().getBlockData() instanceof Directional directional
                ? directional.getFacing()
                : null;

        int delaySeconds = Math.max(0, plugin.getConfig().getInt("anvil_respawn.delay_seconds", 30));
        Bukkit.getScheduler().runTaskLater(plugin, () -> respawnAnvil(location, facing), delaySeconds * 20L);

        if (event.getView().getPlayer() instanceof Player player) {
            broadcastBreakMessage(player.getName());
        }
    }

    private void respawnAnvil(Location location, BlockFace facing) {
        Block block = location.getBlock();
        if (!block.getType().isAir()) {
            return;
        }

        BlockData anvil = Material.ANVIL.createBlockData();
        if (facing != null && anvil instanceof Directional directional) {
            directional.setFacing(facing);
        }
        block.setBlockData(anvil, false);
    }

    private void broadcastBreakMessage(String playerName) {
        List<String> messages = plugin.getConfig().getStringList("anvil_respawn.messages");
        if (!plugin.getConfig().isSet("anvil_respawn.messages")) {
            var defaults = plugin.getConfig().getDefaults();
            if (defaults != null) {
                messages = defaults.getStringList("anvil_respawn.messages");
            }
        }
        if (messages.isEmpty()) {
            return;
        }

        String raw = messages.get(ThreadLocalRandom.current().nextInt(messages.size()));
        Component message;
        try {
            message = MINI_MESSAGE.deserialize(raw.replace("{player}", playerName));
        } catch (ParsingException e) {
            plugin.getLogger().warning("Invalid MiniMessage in anvil_respawn.messages: " + e.getMessage());
            return;
        }
        Bukkit.broadcast(message);
    }
}
