# ZthLobby — DeluxeHub 轻量替代

## 概述

替代 DeluxeHub + ZthPatches(lobby部分) + ZthLobbyFix，仅保留 lobby 实际使用的功能。DeluxeHub 5.4MB，实际只用 3 项，且 3.7.5 二段跳有 regression。

## 功能清单

### 1. 二段跳 (Double Jump)

**触发机制**：`PlayerToggleFlightEvent`

```
玩家在地面起跳 → 空中双击空格 → PlayerToggleFlightEvent(isFlying=true)
→ cancel event → setVelocity(方向 * power_xz, power_y)
→ 不调用 setAllowFlight(false) ← 关键！3.7.5 加了这句导致 bug
→ 玩家落地后允许再次触发
```

**实现要点**：
- 检查 `event.isFlying()` 为 true（玩家试图起飞，不是落地）
- 检查玩家不在 CREATIVE/SPECTATOR
- 检查玩家所在世界不在 `disabled-worlds` 列表
- 检查玩家不持有 `zthlobby.bypass.doublejump` 权限（有则跳过，不触发二段跳）
- 检查玩家脚下 2 格范围内有方块（防止高空二段跳）
- cooldown 检查（秒级）
- 弹射后不设置 `allowFlight=false`，玩家落地后自然恢复

**配置项**：
```yaml
double_jump:
  enabled: true
  launch_power: 2.0      # 水平弹射力度
  launch_power_y: 1.3    # 垂直弹射力度
  cooldown: 0            # 冷却时间（秒），0=无冷却
```

---

### 2. 世界保护 (World Protection)

所有配置项受 `disabled-worlds` 约束。

| 功能 | 监听事件 | 处理 |
|------|---------|------|
| 禁用摔落伤害 | `EntityDamageEvent` (FALL) | cancel |
| 禁用火焰伤害 | `EntityDamageEvent` (FIRE/FIRE_TICK/LAVA) | cancel |
| 禁用溺水伤害 | `EntityDamageEvent` (DROWNING) | cancel |
| 禁用虚空死亡 | `EntityDamageEvent` (VOID) | cancel + teleport to world spawn |
| 禁用饥饿消耗 | `FoodLevelChangeEvent` | cancel |
| 禁用死亡消息 | `PlayerDeathEvent` | `deathMessage(null)` |

**配置项**：
```yaml
world_settings:
  disable_hunger_loss: true
  disable_fall_damage: true
  disable_void_death: true
  disable_fire_damage: true
  disable_drowning: true
  disable_death_message: true
```

---

### 3. 加入灭火 (Join Extinguish)

- 监听 `PlayerJoinEvent`
- `player.setFireTicks(0)`

**配置项**：
```yaml
join_settings:
  extinguish: true
```

---

### 4. 重生恢复飞行 (Respawn Flight Restore)

合并 ZthLobbyFix 的功能（该插件仅此一项功能，可废弃）。

- 监听 `PlayerRespawnEvent`
- `player.setAllowFlight(true)` — 确保死亡重生后二段跳可用

无需配置项，始终开启。

---

### 5. 新玩家出生点传送 (New Player Spawn Warp)

合并 ZthPatches 的 `lobbyNewPlayerSpawnWarpName` 功能。

- 监听 `PlayerJoinEvent`，检查 `!player.hasPlayedBefore()`
- 若为首次加入，延迟 1 秒后通过 HuskHomes API 传送到配置的 warp
- 若 warp 不存在或 HuskHomes 未安装，回退到世界出生点
- 需添加 softdepend: HuskHomes

**配置项**：
```yaml
new_player_spawn:
  enabled: true
  warp_name: lobby-new-player
  delay_ticks: 20
```

**HuskHomes API 依赖**（provided scope）：
```xml
<dependency>
    <groupId>com.github.WiIIiam278</groupId>
    <artifactId>HuskHomes</artifactId>
    <version>4.10</version>
    <scope>provided</scope>
</dependency>
```
需添加 JitPack 仓库：`https://jitpack.io`

---

### 6. 铁砧自动重生 (Anvil Respawn)

云端大厅的铁砧被使用到破裂时，延迟在原位置放回一个完好铁砧，并向全服广播随机彩蛋消息。

- 监听 Paper `AnvilDamagedEvent`，仅处理 `isBreaking() == true` 的损坏
- 仅对不在 `disabled-worlds` 中的世界生效
- 从原方块读取水平朝向；重建的 `ANVIL` 保持相同朝向
- 延迟结束后仅在原位置为空气时放置，不覆盖玩家放置的方块
- 广播消息三选一，使用 MiniMessage 解析，`{player}` 替换为触发玩家的名称；默认浅灰色
- 消息列表可通过 `anvil_respawn.messages` 配置，留空则不广播；解析失败时记录警告并跳过

**配置项**：
```yaml
anvil_respawn:
  enabled: true
  delay_seconds: 30
  messages:
    - "<gray>{player} 刚刚给云端修缮预算敲了个洞，消耗 279 粒铁粒。铁砧：我裂开了，财务也裂开了。</gray>"
    - "<gray>{player} 刚刚把云端的某个坚硬无比的铁方块干碎了，警钟敲烂。</gray>"
    - "<gray>哦，不！作案凶手是 {player}。</gray>"
```

---

## 权限节点

| 权限 | 说明 |
|------|------|
| `zthlobby.bypass.doublejump` | 跳过二段跳处理（不对该玩家施加二段跳） |
| `zthlobby.bypass.worldsettings` | 跳过世界保护处理 |

## 项目结构

```
ZthLobby/
├── pom.xml
├── .gitignore
└── src/
    └── main/
        ├── java/
        │   └── ink/
        │       └── magma/
        │           └── zthlobby/
        │               ├── ZthLobby.java                # 主类，注册 Listener
        │               ├── DoubleJumpListener.java      # 二段跳
        │               ├── WorldProtectionListener.java # 世界保护
        │               ├── PlayerListener.java          # 加入灭火 + 重生飞行
        │               ├── NewPlayerSpawnListener.java  # 新玩家出生点传送
        │               └── AnvilRespawnListener.java    # 铁砧破裂后自动重生
        └── resources/
            ├── plugin.yml
            └── config.yml
```

## pom.xml

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0
                             http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>ink.magma</groupId>
    <artifactId>ZthLobby</artifactId>
<version>1.3.0</version>
    <packaging>jar</packaging>

    <name>ZthLobby</name>
    <description>Lightweight DeluxeHub replacement for Zth lobby server</description>

    <properties>
        <java.version>25</java.version>
        <maven.compiler.source>25</maven.compiler.source>
        <maven.compiler.target>25</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <repositories>
        <repository>
            <id>papermc</id>
            <url>https://repo.papermc.io/repository/maven-public/</url>
        </repository>
        <repository>
            <id>jitpack.io</id>
            <url>https://jitpack.io</url>
        </repository>
    </repositories>

    <dependencies>
        <dependency>
            <groupId>io.papermc.paper</groupId>
            <artifactId>paper-api</artifactId>
            <version>26.1.2.build.72-stable</version>
            <scope>provided</scope>
        </dependency>
        <dependency>
            <groupId>com.github.WiIIiam278</groupId>
            <artifactId>HuskHomes</artifactId>
            <version>4.10</version>
            <scope>provided</scope>
        </dependency>
    </dependencies>

    <build>
        <finalName>${project.artifactId}-${project.version}</finalName>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.13.0</version>
                <configuration>
                    <source>17</source>
                    <target>17</target>
                </configuration>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-jar-plugin</artifactId>
                <version>3.4.1</version>
            </plugin>
        </plugins>
    </build>
</project>
```

## plugin.yml

```yaml
name: ZthLobby
version: '${project.version}'
main: ink.magma.zthlobby.ZthLobby
api-version: '26.1.2'
authors: [ MagmaBlock ]
description: Lightweight lobby features - double jump, world protection, new player spawn
softdepend: [ HuskHomes ]
permissions:
  zthlobby.bypass.doublejump:
    description: Bypass double jump handling
    default: false
  zthlobby.bypass.worldsettings:
    description: Bypass world protection settings
    default: false
```

## config.yml

```yaml
# ZthLobby 配置文件
# 替代 DeluxeHub 的轻量大厅插件

# 不启用的世界（黑名单）
disabled-worlds:
  - world_nether

# 二段跳
double_jump:
  enabled: true
  launch_power: 2.0
  launch_power_y: 1.3
  cooldown: 0

# 世界保护
world_settings:
  disable_hunger_loss: true
  disable_fall_damage: true
  disable_void_death: true
  disable_fire_damage: true
  disable_drowning: true
  disable_death_message: true

# 加入处理
join_settings:
  extinguish: true

# 新玩家出生点传送（需要 HuskHomes）
new_player_spawn:
  enabled: true
  warp_name: lobby-new-player
  delay_ticks: 20  # 延迟传送（tick），0=立即

# 铁砧破裂后自动重生
anvil_respawn:
  enabled: true
  delay_seconds: 30
  messages:
    - "<gray>{player} 刚刚给云端修缮预算敲了个洞，消耗 279 粒铁粒。铁砧：我裂开了，财务也裂开了。</gray>"
    - "<gray>{player} 刚刚把云端的某个坚硬无比的铁方块干碎了，警钟敲烂。</gray>"
    - "<gray>哦，不！作案凶手是 {player}。</gray>"
```

## 实现细节

### ZthLobby.java（主类）

```java
package ink.magma.zthlobby;

import org.bukkit.plugin.java.JavaPlugin;

public final class ZthLobby extends JavaPlugin {

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadConfig();

        getServer().getPluginManager().registerEvents(
            new DoubleJumpListener(this), this);
        getServer().getPluginManager().registerEvents(
            new WorldProtectionListener(this), this);
        getServer().getPluginManager().registerEvents(
            new PlayerListener(this), this);
        getServer().getPluginManager().registerEvents(
            new NewPlayerSpawnListener(this), this);
        getServer().getPluginManager().registerEvents(
            new AnvilRespawnListener(this), this);

        getLogger().info("ZthLobby enabled");
    }
}
```

### DoubleJumpListener.java

```java
package ink.magma.zthlobby;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerToggleFlightEvent;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class DoubleJumpListener implements Listener {

    private final ZthLobby plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public DoubleJumpListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerToggleFlight(PlayerToggleFlightEvent event) {
        Player player = event.getPlayer();

        // 不处理创造/旁观
        if (player.getGameMode() == GameMode.CREATIVE
            || player.getGameMode() == GameMode.SPECTATOR) return;

        // 权限绕过
        if (player.hasPermission("zthlobby.bypass.doublejump")) return;

        // 检查世界
        String worldName = player.getWorld().getName();
        if (plugin.getConfig().getStringList("disabled-worlds").contains(worldName)) return;

        // 检查配置
        if (!plugin.getConfig().getBoolean("double_jump.enabled", true)) return;

        // 只处理起飞事件，忽略落地
        if (!event.isFlying()) return;

        // 检查地面：脚下 2 格内是否有固体方块
        Location loc = player.getLocation().clone();
        boolean nearGround = false;
        for (int y = 1; y <= 2; y++) {
            if (loc.clone().subtract(0, y, 0).getBlock().getType().isSolid()) {
                nearGround = true;
                break;
            }
        }
        if (!nearGround) {
            event.setCancelled(true);
            return;
        }

        // 取消飞行事件
        event.setCancelled(true);

        // 冷却检查
        long cooldownSec = plugin.getConfig().getLong("double_jump.cooldown", 0);
        if (cooldownSec > 0) {
            UUID uuid = player.getUniqueId();
            long now = System.currentTimeMillis();
            Long lastJump = cooldowns.get(uuid);
            if (lastJump != null && now - lastJump < cooldownSec * 1000) {
                return; // 冷却中
            }
            cooldowns.put(uuid, now);
        }

        // 应用二段跳
        double power = plugin.getConfig().getDouble("double_jump.launch_power", 2.0);
        double powerY = plugin.getConfig().getDouble("double_jump.launch_power_y", 1.3);

        Vector direction = player.getLocation().getDirection();
        Vector velocity = direction.multiply(power).setY(powerY);
        player.setVelocity(velocity);

        // 关键：不设置 allowFlight(false)
        player.setFlying(false);
    }
}
```

### WorldProtectionListener.java

```java
package ink.magma.zthlobby;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

public class WorldProtectionListener implements Listener {

    private final ZthLobby plugin;

    public WorldProtectionListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    private boolean isDisabledWorld(String worldName) {
        return plugin.getConfig().getStringList("disabled-worlds").contains(worldName);
    }

    @EventHandler
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.hasPermission("zthlobby.bypass.worldsettings")) return;
        if (isDisabledWorld(player.getWorld().getName())) return;

        DamageCause cause = event.getCause();
        boolean cancel = switch (cause) {
            case FALL       -> plugin.getConfig().getBoolean("world_settings.disable_fall_damage");
            case FIRE, FIRE_TICK, LAVA
                            -> plugin.getConfig().getBoolean("world_settings.disable_fire_damage");
            case DROWNING   -> plugin.getConfig().getBoolean("world_settings.disable_drowning");
            case VOID       -> {
                if (plugin.getConfig().getBoolean("world_settings.disable_void_death")) {
                    // 传送到世界出生点
                    player.teleport(player.getWorld().getSpawnLocation());
                }
                yield plugin.getConfig().getBoolean("world_settings.disable_void_death");
            }
            default -> false;
        };

        if (cancel) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onFoodLevelChange(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.hasPermission("zthlobby.bypass.worldsettings")) return;
        if (isDisabledWorld(player.getWorld().getName())) return;

        if (plugin.getConfig().getBoolean("world_settings.disable_hunger_loss")) {
            event.setCancelled(true);
            // 保持满饥饿值
            player.setFoodLevel(20);
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        if (player.hasPermission("zthlobby.bypass.worldsettings")) return;
        if (isDisabledWorld(player.getWorld().getName())) return;

        if (plugin.getConfig().getBoolean("world_settings.disable_death_message")) {
            event.deathMessage(null);
        }
    }
}
```

### PlayerListener.java

```java
package ink.magma.zthlobby;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

public class PlayerListener implements Listener {

    private final ZthLobby plugin;

    public PlayerListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (plugin.getConfig().getBoolean("join_settings.extinguish", true)) {
            player.setFireTicks(0);
        }
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        // 合并 ZthLobbyFix 功能：重生后恢复飞行权限，保证二段跳可用
        event.getPlayer().setAllowFlight(true);
    }
}
```

### NewPlayerSpawnListener.java

```java
package ink.magma.zthlobby;

import net.william278.huskhomes.api.HuskHomesAPI;
import net.william278.huskhomes.position.World;
import net.william278.huskhomes.user.BukkitUser;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

import java.util.Optional;
import java.util.logging.Level;

public class NewPlayerSpawnListener implements Listener {

    private final ZthLobby plugin;
    private HuskHomesAPI huskHomesAPI;

    public NewPlayerSpawnListener(ZthLobby plugin) {
        this.plugin = plugin;
    }

    private Optional<HuskHomesAPI> getHuskHomes() {
        if (huskHomesAPI != null)
            return Optional.of(huskHomesAPI);
        Plugin huskHomesPlugin = Bukkit.getPluginManager().getPlugin("HuskHomes");
        if (huskHomesPlugin != null) {
            huskHomesAPI = HuskHomesAPI.getInstance();
            return Optional.of(huskHomesAPI);
        }
        return Optional.empty();
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // 只处理首次加入的玩家
        if (player.hasPlayedBefore()) return;

        if (!plugin.getConfig().getBoolean("new_player_spawn.enabled", true))
            return;

        String warpName = plugin.getConfig()
            .getString("new_player_spawn.warp_name", "lobby-new-player");
        long delay = plugin.getConfig()
            .getLong("new_player_spawn.delay_ticks", 20);

        Runnable teleportTask = () -> {
            Optional<HuskHomesAPI> api = getHuskHomes();
            if (api.isEmpty()) {
                plugin.getLogger().warning(
                    "HuskHomes not found, cannot teleport new player to warp");
                player.teleport(player.getWorld().getSpawnLocation());
                return;
            }

            BukkitUser user = BukkitUser.adapt(player);
            World world = World.from(
                player.getWorld().getUID(), player.getWorld().getName());

            api.get().getWarp(warpName).ifPresentOrElse(
                warp -> api.get().teleportBuilder(user)
                    .setTarget(warp)
                    .toTimedTeleport()
                    .execute(),
                () -> {
                    plugin.getLogger().warning(
                        "Warp '" + warpName + "' not found, " +
                        "teleporting new player to world spawn");
                    player.teleport(player.getWorld().getSpawnLocation());
                }
            );
        };

        if (delay > 0) {
            Bukkit.getScheduler().runTaskLater(
                plugin, teleportTask, delay);
        } else {
            teleportTask.run();
        }
    }
}
```

## 部署步骤

1. `mvn clean package` — 生成 `target/ZthLobby-1.3.0.jar`
2. 将 JAR 复制到所有需要大厅功能的服务器 `plugins/`
3. 在 lobby 服务器上：移除 `DeluxeHub-*.jar` + `DeluxeHub/` 目录
4. 移除 `ZthLobbyFix-*.jar`（重生飞行功能已合并）
5. ZthPatches 的 `lobbyNewPlayerSpawnWarpName` 功能已移至本插件，ZthPatches 可按需更新
6. 重启服务器

## Git

```bash
cd /home/ria/projects/ZthLobby
git init
git remote add origin git@github.com:RIA-AED/ZthLobby.git
git add -A
git commit -m "feat: initial ZthLobby - lightweight DeluxeHub + ZthPatches(lobby) replacement"
```
