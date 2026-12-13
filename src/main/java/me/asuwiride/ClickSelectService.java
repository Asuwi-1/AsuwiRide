package me.asuwiride;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * “先输命令、再右键目标”的选择状态。
 *
 * <p>只存很短的一段时间（默认 15 秒），过期自动失效；
 * 玩家下线、重载、拿到目标后都会被清掉。这里不涉及骑乘状态本身，
 * 只是“这个玩家接下来点谁”的临时意图。</p>
 */
public final class ClickSelectService {

    /** 选择模式的用途。 */
    public enum Mode {
        /** 右键后骑到对方身上 */
        RIDE,
        /** 右键后把对方背起来 */
        CARRY
    }

    private record Selection(Mode mode, long expiresAt) {
    }

    private final AsuwiRidePlugin plugin;
    private final Map<UUID, Selection> selections = new HashMap<>();

    ClickSelectService(AsuwiRidePlugin plugin) {
        this.plugin = plugin;
    }

    /** 进入选择模式。 */
    public void start(Player player, Mode mode) {
        final long timeout = Math.max(1, plugin.settings().selectTimeoutSeconds) * 1000L;
        selections.put(player.getUniqueId(), new Selection(mode, System.currentTimeMillis() + timeout));
    }

    /** 当前有效的模式；过期会顺手清掉。 */
    public Mode pending(Player player) {
        final Selection selection = selections.get(player.getUniqueId());
        if (selection == null) {
            return null;
        }
        if (selection.expiresAt() < System.currentTimeMillis()) {
            selections.remove(player.getUniqueId());
            return null;
        }
        return selection.mode();
    }

    /** 取走并清除当前模式（成功执行后调用）。 */
    public Mode take(Player player) {
        final Mode mode = pending(player);
        if (mode != null) {
            selections.remove(player.getUniqueId());
        }
        return mode;
    }

    public boolean active(Player player) {
        return pending(player) != null;
    }

    public void cancel(Player player) {
        selections.remove(player.getUniqueId());
    }

    public void clear() {
        selections.clear();
    }
}
