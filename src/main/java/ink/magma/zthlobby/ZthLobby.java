package ink.magma.zthlobby;

import org.bukkit.plugin.java.JavaPlugin;

public final class ZthLobby extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();

        getServer().getPluginManager().registerEvents(new DoubleJumpListener(this), this);
        getServer().getPluginManager().registerEvents(new WorldProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(new NewPlayerSpawnListener(this), this);
        getServer().getPluginManager().registerEvents(new AnvilRespawnListener(this), this);

        getLogger().info("ZthLobby enabled");
    }
}
