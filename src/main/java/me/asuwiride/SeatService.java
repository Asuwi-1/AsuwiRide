package me.asuwiride;

import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;

/**
 * 隐形座椅。
 *
 * <p>原版把玩家当载具时，乘客挂点是按载具实体类型算的，协议层没有“座位偏移”字段。
 * 想让骑手/被背的人换个高度，只能换一个隐形载具，让玩家坐在它身上。</p>
 *
 * <p>座椅始终是“挂载式”：座椅本身是被载者的乘客，位置由原版决定，完全平滑。
 * 高度只由实体类型决定（生物各有固定挂点；展示实体固定约 1.0）。</p>
 */
public final class SeatService {

    /** 座椅用途。 */
    public enum Mode {
        /** 骑在别人身上 */
        RIDE,
        /** 被背在背上 */
        CARRY
    }

    private final AsuwiRidePlugin plugin;
    private final NamespacedKey seatKey;
    private final NamespacedKey modeKey;
    private final Set<UUID> seats = new HashSet<>();

    /** 历史版本用过的命名空间，清理时一并处理。 */
    private static final java.util.List<String> LEGACY_NAMESPACES =
            java.util.List.of("asuwiride", "asisride", "playerride");

    SeatService(AsuwiRidePlugin plugin) {
        this.plugin = plugin;
        this.seatKey = new NamespacedKey(plugin, "seat");
        this.modeKey = new NamespacedKey(plugin, "seat_mode");
    }

    /** 这个实体是不是我们生成的座椅。 */
    public boolean isSeat(Entity entity) {
        return entity != null && entity.getPersistentDataContainer().has(seatKey, PersistentDataType.BYTE);
    }

    /** 座椅的用途；不是座椅返回 null。 */
    public Mode modeOf(Entity entity) {
        if (!isSeat(entity)) {
            return null;
        }
        final String raw = entity.getPersistentDataContainer().get(modeKey, PersistentDataType.STRING);
        if (Mode.CARRY.name().equals(raw)) {
            return Mode.CARRY;
        }
        return Mode.RIDE;
    }

    /** 在 location 生成一个挂载式座椅（作为被载者的乘客）。 */
    public Entity spawnSeat(Location location, EntityType type, Mode mode) {
        if (type == null || !type.isSpawnable() || location.getWorld() == null) {
            return null;
        }
        try {
            final Entity seat = location.getWorld().spawnEntity(location, type);
            configure(seat, mode);
            seats.add(seat.getUniqueId());
            if (plugin.settings().debug) {
                final org.bukkit.util.BoundingBox box = seat.getBoundingBox();
                plugin.getLogger().info("[debug] seat " + type + " box="
                        + String.format(java.util.Locale.ROOT, "%.2fx%.2fx%.2f", box.getWidthX(), box.getHeight(), box.getWidthZ())
                        + " y=" + String.format(java.util.Locale.ROOT, "%.2f", seat.getLocation().getY()));
            }
            return seat;
        } catch (RuntimeException ex) {
            plugin.getLogger().log(Level.WARNING, "生成座椅实体失败：" + type, ex);
            return null;
        }
    }

    private void configure(Entity seat, Mode mode) {
        seat.getPersistentDataContainer().set(seatKey, PersistentDataType.BYTE, (byte) 1);
        seat.getPersistentDataContainer().set(modeKey, PersistentDataType.STRING, mode.name());
        // 记分板标签方便管理员手动清理：/kill @e[tag=asuwiride_seat]
        seat.addScoreboardTag("asuwiride_seat");

        seat.setSilent(true);
        seat.setInvulnerable(true);
        seat.setGravity(false);
        seat.setPersistent(false);
        seat.setFireTicks(0);

        if (seat instanceof LivingEntity living) {
            living.setInvisible(true);
            // 会成长的生物一律锁住年龄。
            // 蝌蚪尤其重要：它不属于 Ageable，长大后会变成青蛙（新实体），
            // 标签和隐形标记全部丢失，座椅就会“长大显形”。
            if (living instanceof org.bukkit.entity.Tadpole tadpole) {
                tadpole.setAge(0);
                tadpole.setAgeLock(true);
            } else if (living instanceof Ageable ageable) {
                ageable.setAgeLock(true);
            }
            living.setCollidable(false);
            living.setCanPickupItems(false);
            living.setRemoveWhenFarAway(false);
            living.setFallDistance(0F);
            if (living instanceof Mob mob) {
                mob.setAI(false);
                mob.setAware(false);
            }
        }

        if (seat instanceof ArmorStand stand) {
            // 标记模式：没有碰撞箱，不参与客户端射线检测
            stand.setMarker(true);
        }

        if (seat instanceof Display display) {
            display.setDisplayWidth(0.0F);
            display.setDisplayHeight(0.0F);
        }
    }

    /** 删除座椅，坐在上面的玩家会被原版弹出来。 */
    public void removeSeat(Entity seat) {
        if (seat == null) {
            return;
        }
        seats.remove(seat.getUniqueId());
        if (!seat.isValid()) {
            return;
        }

        // 先让乘客下车：这一步才会产生“set_passengers”包
        seat.eject();

        // 不能立刻删实体：服务端要等这一 tick 的实体追踪阶段才发“下车”包，
        // 提前删掉客户端只收到“实体消失”，人会悬在空中不掉下来。
        if (plugin.isEnabled()) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> removeEntity(seat), 5L);
        } else {
            removeEntity(seat);
        }
    }

    private void removeEntity(Entity seat) {
        if (seat.isValid()) {
            seat.remove();
        }
    }

    /**
     * 定时清理：座椅必须“坐在玩家身上且身上有玩家”，否则删掉。
     * 这样玩家掉线、死亡、被踢、插件冲突之后都不会留下隐形实体。
     */
    public void cleanup() {
        if (seats.isEmpty()) {
            return;
        }
        for (UUID id : Set.copyOf(seats)) {
            final Entity seat = plugin.getServer().getEntity(id);
            if (seat == null) {
                continue; // 区块还没加载，先留着
            }
            final boolean valid = seat.isValid()
                    && seat.getVehicle() instanceof Player
                    && seat.getPassengers().stream().anyMatch(passenger -> passenger instanceof Player);
            if (!valid) {
                removeSeat(seat);
                continue;
            }
            // 兜底：万一某次传送/存档把隐形标记弄丢了，重新压回去
            if (seat instanceof LivingEntity living && !living.isInvisible()) {
                living.setInvisible(true);
            }
            if (seat instanceof org.bukkit.entity.Tadpole tadpole && !tadpole.getAgeLock()) {
                tadpole.setAge(0);
                tadpole.setAgeLock(true);
            } else if (seat instanceof Ageable ageable && !ageable.getAgeLock()) {
                ageable.setAgeLock(true);
            }
        }
    }

    /** 这个实体是不是我们（任意历史版本）生成的座椅。 */
    public boolean isAnySeat(Entity entity) {
        if (entity == null) {
            return false;
        }
        for (String namespace : LEGACY_NAMESPACES) {
            if (entity.getPersistentDataContainer().has(new NamespacedKey(namespace, "seat"), PersistentDataType.BYTE)) {
                return true;
            }
        }
        for (String namespace : LEGACY_NAMESPACES) {
            if (entity.getScoreboardTags().contains(namespace + "_seat")) {
                return true;
            }
        }
        return false;
    }

    /** 启动时扫一遍已加载的实体，清掉上次崩溃留下的座椅（含旧版本残留）。 */
    public void cleanupOrphans() {
        final int removed = purgeLeftovers();
        if (removed > 0) {
            plugin.getLogger().info("清理了 " + removed + " 个上次残留的座椅实体。");
        }
    }

    /**
     * 清掉所有已加载世界里、任何历史版本的座椅实体。
     * 用于 /ride cleanup 手动兜底。
     */
    public int purgeLeftovers() {
        int removed = 0;
        for (org.bukkit.World world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (isAnySeat(entity)) {
                    entity.eject();
                    entity.remove();
                    seats.remove(entity.getUniqueId());
                    removed++;
                }
            }
        }
        return removed;
    }

    /**
     * 清理“蝌蚪座椅长大变成的青蛙”。
     *
     * <p>变态会产生新实体，标签和隐形标记全部丢失，按标签扫不到。
     * 由于无法可靠区分“座椅变的青蛙”和玩家自己养的青蛙，这里不做自动清理，
     * 只提供给管理员手动调用（/ride cleanup frogs）。</p>
     */
    public int purgeFrogs() {
        int removed = 0;
        for (org.bukkit.World world : plugin.getServer().getWorlds()) {
            for (Entity entity : world.getEntities()) {
                if (entity instanceof org.bukkit.entity.Frog frog) {
                    frog.eject();
                    frog.remove();
                    removed++;
                }
            }
        }
        return removed;
    }

    public void removeAll() {
        for (UUID id : Set.copyOf(seats)) {
            final Entity seat = plugin.getServer().getEntity(id);
            if (seat != null) {
                removeSeat(seat);
            }
        }
        seats.clear();
    }

    public int count() {
        return seats.size();
    }
}
