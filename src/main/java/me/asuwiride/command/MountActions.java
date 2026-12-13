package me.asuwiride.command;

import me.asuwiride.Messages;
import me.asuwiride.AsuwiRidePlugin;
import me.asuwiride.RideService.MountResult;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * 骑乘 / 背人的结果提示。
 *
 * <p>命令（{@code /ride 玩家}）和右键选择模式都会调用这里，
 * 保证两条入口的提示、音效完全一致。</p>
 */
public final class MountActions {

    private MountActions() {
    }

    /** 我骑到 target 身上，返回结果。 */
    public static MountResult ride(AsuwiRidePlugin plugin, Player rider, Player target) {
        final Messages msg = plugin.messages();
        final MountResult result = plugin.rideService().mount(rider, target);
        switch (result) {
            case SUCCESS -> {
                msg.send(rider, "ride-success", "player", target.getName());
                if (plugin.settings().notifyVehicle) {
                    msg.send(target, "vehicle-notify", "player", rider.getName());
                }
                playSound(plugin, rider, Sound.ENTITY_HORSE_SADDLE, 0.8F, 1.2F);
            }
            case SELF -> msg.send(rider, "self-ride");
            case ALREADY_RIDING -> msg.send(rider, "already-riding", "player", target.getName());
            case CYCLE -> msg.send(rider, "cycle", "player", target.getName());
            case OCCUPIED -> msg.send(rider, "occupied", "player", target.getName());
            case STACK_LIMIT -> msg.send(rider, "stack-limit", "limit", plugin.settings().maxStack);
            case DIFFERENT_WORLD -> msg.send(rider, "different-world");
            case WORLD_DISABLED -> msg.send(rider, "world-disabled");
            case TARGET_DISABLED -> msg.send(rider, "target-disabled", "player", target.getName());
            case COOLDOWN -> msg.send(rider, "cooldown",
                    "seconds", String.format(Locale.ROOT, "%.1f", plugin.rideService().cooldownRemainingMillis(rider) / 1000.0D));
            case TOO_FAR -> msg.send(rider, "too-far", "limit", Players.trimNumber(plugin.settings().maxDistance));
            default -> msg.send(rider, "mount-failed");
        }
        return result;
    }

    /** 我把 target 背起来，返回结果。 */
    public static MountResult carry(AsuwiRidePlugin plugin, Player carrier, Player target) {
        final Messages msg = plugin.messages();
        final MountResult result = plugin.rideService().carry(carrier, target);
        switch (result) {
            case SUCCESS -> {
                msg.send(carrier, "carry-success", "player", target.getName());
                msg.send(target, "carry-target", "player", carrier.getName());
                playSound(plugin, carrier, Sound.ENTITY_HORSE_SADDLE, 0.8F, 0.9F);
            }
            case SELF -> msg.send(carrier, "carry-self");
            case ALREADY_RIDING -> msg.send(carrier, "carry-already", "player", target.getName());
            case CYCLE -> msg.send(carrier, "carry-cycle", "player", target.getName());
            case OCCUPIED -> msg.send(carrier, "carry-occupied");
            case STACK_LIMIT -> msg.send(carrier, "stack-limit", "limit", plugin.settings().maxStack);
            case DIFFERENT_WORLD -> msg.send(carrier, "different-world");
            case WORLD_DISABLED -> msg.send(carrier, "world-disabled");
            case TARGET_DISABLED -> msg.send(carrier, "carry-target-disabled", "player", target.getName());
            case COOLDOWN -> msg.send(carrier, "cooldown",
                    "seconds", String.format(Locale.ROOT, "%.1f", plugin.rideService().cooldownRemainingMillis(target) / 1000.0D));
            case TOO_FAR -> msg.send(carrier, "too-far", "limit", Players.trimNumber(plugin.settings().maxDistance));
            default -> msg.send(carrier, "mount-failed");
        }
        return result;
    }

    private static void playSound(AsuwiRidePlugin plugin, Player player, Sound sound, float volume, float pitch) {
        if (!plugin.settings().playSounds) {
            return;
        }
        try {
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (RuntimeException ignored) {
            // 不同服务端版本的音效注册表可能变化，放不出声音不影响功能
        }
    }
}
