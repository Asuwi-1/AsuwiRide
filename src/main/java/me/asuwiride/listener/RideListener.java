package me.asuwiride.listener;

import me.asuwiride.ClickSelectService;
import me.asuwiride.AsuwiRidePlugin;
import me.asuwiride.RideService.MountResult;
import me.asuwiride.command.MountActions;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;

/**
 * 骑乘 / 背人相关的自动保护逻辑：潜行下车、受伤下车、死亡 / 掉线清理、背人时禁止攻击。
 */
public final class RideListener implements Listener {

    private final AsuwiRidePlugin plugin;

    public RideListener(AsuwiRidePlugin plugin) {
        this.plugin = plugin;
    }

    /** 骑在别人身上、或被别人背着时，按 Shift 会自动下来。 */
    @EventHandler(ignoreCancelled = true)
    public void onToggleSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) {
            return;
        }
        final Player player = event.getPlayer();
        if (!plugin.settings().sneakToDismount) {
            return;
        }
        final Player vehicle = plugin.rideService().vehicleOf(player);
        if (vehicle == null) {
            return;
        }
        final boolean carried = plugin.rideService().isCarried(player);
        if (plugin.settings().debug) {
            plugin.getLogger().info("[debug] 潜行下车：" + player.getName());
        }
        if (plugin.rideService().dismount(player)) {
            plugin.messages().send(player,
                    carried ? "carry-drop-target" : "dismount-success",
                    "player", vehicle.getName());
        }
    }

    /**
     * 两种保护：
     * <ul>
     *   <li>骑手受伤免疫（可选），防止被带进岩浆 / 被怪物打下坐骑；</li>
     *   <li>被骑的人挨打时把身上的玩家放下来，避免“人肉盾牌”。</li>
     * </ul>
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (plugin.settings().protectRiders && plugin.rideService().vehicleOf(player) != null) {
            event.setCancelled(true);
            return;
        }

        if (plugin.settings().dismountOnVehicleDamage && !plugin.rideService().playerPassengers(player).isEmpty()) {
            if (plugin.settings().debug) {
                plugin.getLogger().info("[debug] 被骑者受伤，放下乘客：" + player.getName());
            }
            plugin.rideService().dismountPassengers(player);
        }
    }

    /** 被背在背上的人默认不能攻击，防止“背着一个会砍人的炮台”。 */
    @EventHandler(ignoreCancelled = true)
    public void onCarriedAttack(EntityDamageByEntityEvent event) {
        if (plugin.settings().carryAllowAttack) {
            return;
        }
        final Player attacker = resolveAttacker(event.getDamager());
        if (attacker == null || !plugin.rideService().isCarried(attacker)) {
            return;
        }
        event.setCancelled(true);
    }

    /**
     * 骑乘 / 背人的双方互相攻击无效。
     *
     * <p>两人贴在一起时，剑一挥很容易误伤背上/身下的人，这条规则把同一组人梯内部的伤害全挡掉；
     * 对第三方的伤害不受影响。</p>
     */
    @EventHandler(ignoreCancelled = true)
    public void onPairDamage(EntityDamageByEntityEvent event) {
        if (!plugin.settings().protectPair) {
            return;
        }
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        final Player attacker = resolveAttacker(event.getDamager());
        if (attacker == null || attacker.equals(victim)) {
            return;
        }
        if (plugin.rideService().isSameRide(attacker, victim)) {
            event.setCancelled(true);
        }
    }

    private static Player resolveAttacker(Entity damager) {
        if (damager instanceof Player player) {
            return player;
        }
        if (damager instanceof Projectile projectile && projectile.getShooter() instanceof Player player) {
            return player;
        }
        return null;
    }

    /** 被骑的人死了，把身上的玩家放下来；骑手 / 被背的人自己死了，也把椅子收掉。 */
    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (plugin.settings().dismountOnVehicleDeath) {
            plugin.rideService().dismountPassengers(event.getEntity());
        }
        plugin.rideService().dismount(event.getEntity());
    }

    /** 人下线了，先把身上的玩家放下来、把自己的椅子收掉，避免留下隐形实体。 */
    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        final Player player = event.getPlayer();
        plugin.selection().cancel(player);
        plugin.rideService().dismount(player);
        plugin.rideService().dismountPassengers(player);
    }

    /**
     * “先输命令、再右键目标”的入口。
     *
     * <p>成功才消耗选择状态；失败（比如对方身上有人）时保留状态，
     * 玩家可以直接换个目标再右键，不用重新输命令。</p>
     */
    @EventHandler(ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        final Player player = event.getPlayer();
        final ClickSelectService.Mode mode = plugin.selection().pending(player);
        if (mode == null) {
            return;
        }
        if (!(event.getRightClicked() instanceof Player target)) {
            plugin.messages().send(player, "select-not-player");
            return;
        }
        event.setCancelled(true);

        if (mode == ClickSelectService.Mode.CARRY && !plugin.settings().carryEnabled) {
            plugin.selection().cancel(player);
            plugin.messages().send(player, "carry-disabled");
            return;
        }

        final MountResult result = mode == ClickSelectService.Mode.RIDE
                ? MountActions.ride(plugin, player, target)
                : MountActions.carry(plugin, player, target);
        if (result == MountResult.SUCCESS) {
            plugin.selection().take(player);
        }
    }

    // ------------------------------------------------------------------
    // 调试日志（settings.debug: true 时才输出）
    // ------------------------------------------------------------------

    /** 方块交互（左/右键方块、右键空气）。用来确认客户端到底有没有把“使用方块”发上来。 */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDebugBlockInteract(PlayerInteractEvent event) {
        if (!plugin.settings().debug) {
            return;
        }
        final Player player = event.getPlayer();
        final Player vehicle = plugin.rideService().vehicleOf(player);
        plugin.getLogger().info("[debug] block " + player.getName()
                + " action=" + event.getAction()
                + " block=" + (event.getClickedBlock() == null ? "air"
                : event.getClickedBlock().getType() + "@"
                + event.getClickedBlock().getX() + "," + event.getClickedBlock().getY() + "," + event.getClickedBlock().getZ())
                + " riding=" + (vehicle == null ? "-" : vehicle.getName()));
    }

    /** 右键实体。如果是它把方块交互抢走了，这里会看到目标是哪个实体。 */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDebugEntityInteract(PlayerInteractEntityEvent event) {
        if (!plugin.settings().debug) {
            return;
        }
        final Player player = event.getPlayer();
        final Player vehicle = plugin.rideService().vehicleOf(player);
        plugin.getLogger().info("[debug] entity " + player.getName()
                + " target=" + event.getRightClicked().getType()
                + " riding=" + (vehicle == null ? "-" : vehicle.getName()));
    }

    /** 左键攻击。看看打中的到底是目标怪，还是挡在中间的隐形座椅/对方。 */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDebugAttack(EntityDamageByEntityEvent event) {
        if (!plugin.settings().debug) {
            return;
        }
        final Player attacker = resolveAttacker(event.getDamager());
        if (attacker == null) {
            return;
        }
        final Player vehicle = plugin.rideService().vehicleOf(attacker);
        plugin.getLogger().info("[debug] attack " + attacker.getName()
                + " -> " + event.getEntity().getType()
                + " riding=" + (vehicle == null ? "-" : vehicle.getName())
                + " cancelled=" + event.isCancelled());
    }
}
