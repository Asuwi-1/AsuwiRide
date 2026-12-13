package me.asuwiride;

import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 骑乘 / 背人的全部业务逻辑。
 *
 * <p>这里<b>不保存</b>任何“谁骑着谁”的缓存：Bukkit 的载具/乘客关系本身就是唯一事实来源。
 * 唯一额外存在的东西是“隐形座椅”实体（见 {@link SeatService}），
 * 所以所有链路查询都会先跳过座椅，再判断真正的载具是不是玩家。</p>
 *
 * <p>骑乘和背人共用同一套载具机制：
 * <ul>
 *   <li>骑乘 = 我坐到你身上（你是载具），用 {@code /ride}；</li>
 *   <li>背人 = 你坐到我背上（我是载具），用 {@code /carry}，只是默认座椅高度不同。</li>
 * </ul>
 * 两者的区别只在“谁发起”“用哪个座椅实体”，校验、清理、人梯判定完全共用。</p>
 */
public final class RideService {

    /** 骑乘结果，命令层据此选择提示文案。 */
    public enum MountResult {
        SUCCESS,
        FAILED,
        SELF,
        ALREADY_RIDING,
        CYCLE,
        OCCUPIED,
        STACK_LIMIT,
        DIFFERENT_WORLD,
        WORLD_DISABLED,
        TARGET_DISABLED,
        COOLDOWN,
        TOO_FAR
    }

    private static final int MAX_CHAIN_SCAN = 64;

    private final AsuwiRidePlugin plugin;
    private final NamespacedKey allowRideKey;
    private final NamespacedKey allowCarryKey;
    private final Map<UUID, Long> cooldownUntil = new HashMap<>();
    /** 正被背着的玩家（不用座椅时也能区分“骑”和“背”） */
    private final Set<UUID> carried = new HashSet<>();
    /** 正在由插件主动下车，避免被“自动重挂”又挂回去 */
    private final Set<UUID> pluginDismounts = new HashSet<>();

    RideService(AsuwiRidePlugin plugin) {
        this.plugin = plugin;
        this.allowRideKey = new NamespacedKey(plugin, "allow_ride");
        this.allowCarryKey = new NamespacedKey(plugin, "allow_carry");
    }

    // ------------------------------------------------------------------
    // 查询
    // ------------------------------------------------------------------

    /** 玩家是否正骑在另一个玩家身上（坐椅子的情况也算）。 */
    public boolean isRidingPlayer(Player player) {
        return vehicleOf(player) != null;
    }

    /** 玩家真正骑着的玩家，没有则返回 null。 */
    public Player vehicleOf(Player rider) {
        final Entity vehicle = physicalVehicle(rider);
        return vehicle instanceof Player player ? player : null;
    }

    /** 玩家是否正被另一个玩家背着。 */
    public boolean isCarried(Player player) {
        if (carried.contains(player.getUniqueId())) {
            return true;
        }
        final Entity vehicle = player.getVehicle();
        return plugin.seatService().isSeat(vehicle)
                && plugin.seatService().modeOf(vehicle) == SeatService.Mode.CARRY;
    }

    /** 跳过隐形座椅，返回真正的载具（可能是玩家，也可能是别的实体）。 */
    private Entity physicalVehicle(Entity entity) {
        Entity vehicle = entity.getVehicle();
        while (vehicle != null && plugin.seatService().isSeat(vehicle)) {
            vehicle = vehicle.getVehicle();
        }
        return vehicle;
    }

    /** 载具身上所有的玩家乘客（穿透隐形座椅，忽略盔甲架之类的非玩家乘客）。 */
    public List<Player> playerPassengers(Player vehicle) {
        final List<Entity> passengers = vehicle.getPassengers();
        final List<Player> result = new ArrayList<>(passengers.size());
        for (Entity passenger : passengers) {
            if (passenger instanceof Player player) {
                result.add(player);
            } else if (plugin.seatService().isSeat(passenger)) {
                for (Entity seatPassenger : passenger.getPassengers()) {
                    if (seatPassenger instanceof Player player) {
                        result.add(player);
                    }
                }
            }
        }
        return result;
    }

    /** 从 stackBottom 开始往上数，这条“人梯”一共有几个玩家（含 stackBottom 本人）。 */
    public int stackDepth(Player stackBottom) {
        int depth = 1;
        Entity current = stackBottom;
        for (int i = 0; i < MAX_CHAIN_SCAN; i++) {
            final Entity vehicle = physicalVehicle(current);
            if (!(vehicle instanceof Player above)) {
                break;
            }
            depth++;
            current = above;
        }
        return depth;
    }

    /** start 的载具链上是否存在 target（用来判断再骑上去会不会绕成环）。 */
    public boolean chainContains(Player start, Player target) {
        Entity current = start;
        for (int i = 0; i < MAX_CHAIN_SCAN; i++) {
            final Entity vehicle = physicalVehicle(current);
            if (!(vehicle instanceof Player above)) {
                return false;
            }
            if (above.getUniqueId().equals(target.getUniqueId())) {
                return true;
            }
            current = above;
        }
        return false;
    }

    /** 两个玩家是否在同一条骑乘/背人链上（同一个人梯）。 */
    public boolean isSameRide(Player first, Player second) {
        return first != null && second != null && rootOf(first).equals(rootOf(second));
    }

    private Player rootOf(Player player) {
        Player current = player;
        for (int i = 0; i < MAX_CHAIN_SCAN; i++) {
            final Player vehicle = vehicleOf(current);
            if (vehicle == null) {
                break;
            }
            current = vehicle;
        }
        return current;
    }

    /** 该玩家是否允许别人骑到自己身上（默认允许）。 */
    public boolean allowsRiding(Player player) {
        return flag(player, allowRideKey);
    }

    /** 该玩家是否允许别人把自己背起来（默认允许）。 */
    public boolean allowsCarrying(Player player) {
        return flag(player, allowCarryKey);
    }

    /** 切换“允许被骑”开关，返回切换后的状态。 */
    public boolean toggleAllowsRiding(Player player) {
        return toggleFlag(player, allowRideKey);
    }

    /** 切换“允许被背”开关，返回切换后的状态。 */
    public boolean toggleAllowsCarrying(Player player) {
        return toggleFlag(player, allowCarryKey);
    }

    private boolean flag(Player player, NamespacedKey key) {
        final Byte value = player.getPersistentDataContainer().get(key, PersistentDataType.BYTE);
        return value == null || value != 0;
    }

    private boolean toggleFlag(Player player, NamespacedKey key) {
        final boolean next = !flag(player, key);
        player.getPersistentDataContainer().set(key, PersistentDataType.BYTE, (byte) (next ? 1 : 0));
        return next;
    }

    /** 剩余冷却毫秒数，0 表示可以骑。 */
    public long cooldownRemainingMillis(Player rider) {
        final Long until = cooldownUntil.get(rider.getUniqueId());
        if (until == null) {
            return 0L;
        }
        final long remaining = until - System.currentTimeMillis();
        if (remaining <= 0L) {
            cooldownUntil.remove(rider.getUniqueId());
            return 0L;
        }
        return remaining;
    }

    // ------------------------------------------------------------------
    // 操作
    // ------------------------------------------------------------------

    /** 我（rider）骑到 vehicle 身上。 */
    public MountResult mount(Player rider, Player vehicle) {
        final MountResult result = attach(rider, vehicle, plugin.settings().seatEnabled, plugin.settings().seatType,
                SeatService.Mode.RIDE);
        if (result == MountResult.SUCCESS) {
            scheduleVerify(rider, vehicle, plugin.settings().seatEnabled, plugin.settings().seatType,
                    SeatService.Mode.RIDE, 0);
        }
        return result;
    }

    /** 我（carrier）把 passenger 背到背上。 */
    public MountResult carry(Player carrier, Player passenger) {
        if (!plugin.settings().carryEnabled) {
            return MountResult.FAILED;
        }
        final MountResult result = attach(passenger, carrier, plugin.settings().carrySeatEnabled,
                plugin.settings().carrySeatType, SeatService.Mode.CARRY);
        if (result == MountResult.SUCCESS) {
            scheduleVerify(passenger, carrier, plugin.settings().carrySeatEnabled,
                    plugin.settings().carrySeatType, SeatService.Mode.CARRY, 0);
        }
        return result;
    }

    /**
     * 挂载后 0.5 秒检查一次：如果人已经被下车（且不是玩家自己下的），自动重挂。
     *
     * <p>用来兜住客户端残留的坐骑状态：服务端重启后客户端可能还记着旧坐骑，
     * 第一次挂载的包会把它覆盖掉，再挂一次通常就正常。</p>
     */
    private void scheduleVerify(Player passenger, Player vehicle, boolean useSeat, EntityType seatType,
                                SeatService.Mode mode, int attempt) {
        if (plugin.settings().autoRemountTries <= 0 || attempt >= plugin.settings().autoRemountTries) {
            return;
        }
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!passenger.isOnline() || !vehicle.isOnline()) {
                return;
            }
            if (passenger.getVehicle() != null) {
                return; // 还骑着，正常
            }
            if (pluginDismounts.contains(passenger.getUniqueId())) {
                return; // 玩家自己下的
            }
            if (plugin.settings().debug) {
                plugin.getLogger().info("[debug] 自动重挂 " + passenger.getName() + " -> "
                        + vehicle.getName() + "（第 " + (attempt + 1) + " 次）");
            }
            if (attach(passenger, vehicle, useSeat, seatType, mode) == MountResult.SUCCESS) {
                scheduleVerify(passenger, vehicle, useSeat, seatType, mode, attempt + 1);
            }
        }, 10L);
    }

    /**
     * 把 passenger 挂到 vehicle 身上。
     *
     * <p>所有层都用同一种座椅实体（{@code seatType}），不再区分第一层/第二层。</p>
     */
    private MountResult attach(Player passenger, Player vehicle, boolean useSeat, EntityType seatType,
                               SeatService.Mode mode) {
        final Settings settings = plugin.settings();

        if (passenger.getUniqueId().equals(vehicle.getUniqueId())) {
            return MountResult.SELF;
        }
        if (vehicleOf(passenger) == vehicle) {
            return MountResult.ALREADY_RIDING;
        }
        if (!passenger.getWorld().equals(vehicle.getWorld())) {
            return MountResult.DIFFERENT_WORLD;
        }
        if (settings.isWorldDisabled(passenger.getWorld().getName())) {
            return MountResult.WORLD_DISABLED;
        }
        // vehicle 上面已经有 passenger 的话，再挂上去就成环了
        if (chainContains(vehicle, passenger)) {
            return MountResult.CYCLE;
        }
        // 骑乘看“被骑的人”的开关；背人看“被背的人”的开关
        final Player consent = mode == SeatService.Mode.CARRY ? passenger : vehicle;
        final boolean allowed = mode == SeatService.Mode.CARRY ? allowsCarrying(consent) : allowsRiding(consent);
        if (!allowed) {
            return MountResult.TARGET_DISABLED;
        }
        // 原版一个载具只能挂一个乘客，硬挂会把人顶下去，所以直接拒绝
        if (!playerPassengers(vehicle).isEmpty()) {
            return MountResult.OCCUPIED;
        }
        if (stackDepth(vehicle) + 1 > settings.maxStack) {
            return MountResult.STACK_LIMIT;
        }
        if (settings.maxDistance > 0.0D
                && passenger.getLocation().distanceSquared(vehicle.getLocation()) > settings.maxDistance * settings.maxDistance) {
            return MountResult.TOO_FAR;
        }
        if (cooldownRemainingMillis(passenger) > 0L) {
            return MountResult.COOLDOWN;
        }

        // 先脱离原来的坐骑（连同旧座椅），否则 Bukkit 会拒绝新的载具
        if (passenger.getVehicle() != null) {
            dismount(passenger);
        }

        final Entity expected;
        if (useSeat) {
            final Entity seat = plugin.seatService().spawnSeat(vehicle.getLocation(), seatType, mode);
            if (seat == null) {
                return MountResult.FAILED;
            }
            vehicle.addPassenger(seat);
            if (seat.getVehicle() != vehicle) {
                plugin.seatService().removeSeat(seat);
                return MountResult.FAILED;
            }
            seat.addPassenger(passenger);
            expected = seat;
        } else {
            vehicle.addPassenger(passenger);
            expected = vehicle;
        }

        if (passenger.getVehicle() != expected) {
            if (expected != vehicle) {
                plugin.seatService().removeSeat(expected);
            }
            return MountResult.FAILED;
        }

        passenger.setFallDistance(0.0F);
        if (mode == SeatService.Mode.CARRY) {
            carried.add(passenger.getUniqueId());
        } else {
            carried.remove(passenger.getUniqueId());
        }
        startCooldown(passenger, settings.cooldownSeconds);
        return MountResult.SUCCESS;
    }

    /** 让 rider 从他当前的坐骑（或被背着的位置）上下来。返回是否真的下来了。 */
    public boolean dismount(Player rider) {
        final Entity vehicle = rider.getVehicle();
        if (vehicle == null) {
            return false;
        }
        if (plugin.settings().debug) {
            plugin.getLogger().info("[debug] dismount " + rider.getName()
                    + " from " + vehicle.getType() + " (" + vehicle.getUniqueId() + ")");
        }
        pluginDismounts.add(rider.getUniqueId());
        try {
            if (plugin.seatService().isSeat(vehicle)) {
                plugin.seatService().removeSeat(vehicle);
            } else {
                vehicle.removePassenger(rider);
            }
        } finally {
            pluginDismounts.remove(rider.getUniqueId());
        }
        carried.remove(rider.getUniqueId());
        final boolean left = rider.getVehicle() == null;
        if (left && plugin.settings().resetFallOnDismount) {
            rider.setFallDistance(0.0F);
        }
        return left;
    }

    /** 让 vehicle 身上的所有玩家下来，返回放下来的人数。 */
    public int dismountPassengers(Player vehicle) {
        int count = 0;
        for (Player passenger : playerPassengers(vehicle)) {
            if (dismount(passenger)) {
                count++;
            }
        }
        return count;
    }

    /** 插件卸载时兜底：把所有还挂在别人身上的玩家放下来，并清掉椅子。 */
    public void dismountAll() {
        for (Player online : plugin.getServer().getOnlinePlayers()) {
            dismountPassengers(online);
            if (plugin.seatService().isSeat(online.getVehicle())) {
                dismount(online);
            }
        }
        plugin.seatService().removeAll();
        cooldownUntil.clear();
    }

    private void startCooldown(Player rider, int seconds) {
        if (seconds <= 0) {
            return;
        }
        cooldownUntil.put(rider.getUniqueId(), System.currentTimeMillis() + seconds * 1000L);
    }
}
