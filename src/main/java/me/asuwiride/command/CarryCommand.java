package me.asuwiride.command;

import me.asuwiride.ClickSelectService;
import me.asuwiride.Messages;
import me.asuwiride.AsuwiRidePlugin;
import me.asuwiride.RideService.MountResult;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * /carry —— 背人。
 *
 * <p>不带参数时：
 * <ul>
 *   <li>背上有人 → 放下；</li>
 *   <li>背上没人 → 进入“右键选择”模式，右键一个玩家就背起来；再输一次取消。</li>
 * </ul>
 * 带参数时直接背 {@code /carry <玩家>}。</p>
 */
public final class CarryCommand implements TabExecutor {

    private final AsuwiRidePlugin plugin;

    public CarryCommand(AsuwiRidePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return handleEmpty(sender);
        }
        if (args[0].equalsIgnoreCase("toggle")) {
            return toggle(sender, args);
        }
        return carry(sender, args);
    }

    // ------------------------------------------------------------------
    // /carry toggle [玩家] —— 开关“允许被别人背”
    // ------------------------------------------------------------------

    private boolean toggle(CommandSender sender, String[] args) {
        final Messages msg = plugin.messages();
        if (!sender.hasPermission("asuwiride.toggle")) {
            msg.send(sender, "no-permission");
            return true;
        }

        final Player target;
        final boolean other;
        if (args.length >= 2) {
            if (!sender.hasPermission("asuwiride.admin")) {
                msg.send(sender, "no-permission");
                return true;
            }
            target = Players.find(args[1]);
            if (target == null) {
                msg.send(sender, "player-not-found", "player", args[1]);
                return true;
            }
            other = true;
        } else {
            if (!(sender instanceof Player player)) {
                msg.send(sender, "player-only");
                return true;
            }
            target = player;
            other = false;
        }

        final boolean allowed = plugin.rideService().toggleAllowsCarrying(target);
        if (other) {
            msg.send(sender, allowed ? "carry-toggle-on-other" : "carry-toggle-off-other", "player", target.getName());
        } else {
            msg.send(target, allowed ? "carry-toggle-on" : "carry-toggle-off");
        }
        return true;
    }

    // ------------------------------------------------------------------
    // /carry —— 放下 / 进入右键选择模式
    // ------------------------------------------------------------------

    private boolean handleEmpty(CommandSender sender) {
        final Messages msg = plugin.messages();
        if (!(sender instanceof Player carrier)) {
            msg.send(sender, "player-only");
            return true;
        }
        if (!carrier.hasPermission("asuwiride.carry")) {
            msg.send(carrier, "no-permission");
            return true;
        }
        if (!plugin.settings().carryEnabled) {
            msg.send(carrier, "carry-disabled");
            return true;
        }

        if (!plugin.rideService().playerPassengers(carrier).isEmpty()) {
            return drop(carrier);
        }
        if (plugin.selection().active(carrier)) {
            plugin.selection().cancel(carrier);
            msg.send(carrier, "select-cancelled");
            return true;
        }
        plugin.selection().start(carrier, ClickSelectService.Mode.CARRY);
        msg.send(carrier, "select-carry", "seconds", plugin.settings().selectTimeoutSeconds);
        return true;
    }

    // ------------------------------------------------------------------
    // /carry <玩家> —— 把对方背起来
    // ------------------------------------------------------------------

    private boolean carry(CommandSender sender, String[] args) {
        final Messages msg = plugin.messages();

        // 管理员：/carry <背人者> <被背者>，强制某人背起某人
        if (args.length >= 2) {
            if (!sender.hasPermission("asuwiride.admin")) {
                msg.send(sender, "no-permission");
                return true;
            }
            final Player carrier = Players.find(args[0]);
            final Player target = Players.find(args[1]);
            if (carrier == null) {
                msg.send(sender, "player-not-found", "player", args[0]);
                return true;
            }
            if (target == null) {
                msg.send(sender, "player-not-found", "player", args[1]);
                return true;
            }
            if (MountActions.carry(plugin, carrier, target) == MountResult.SUCCESS) {
                msg.send(sender, "admin-carry-success", "a", carrier.getName(), "b", target.getName());
            }
            return true;
        }

        if (!(sender instanceof Player carrier)) {
            msg.send(sender, "player-only");
            return true;
        }
        if (!carrier.hasPermission("asuwiride.carry")) {
            msg.send(carrier, "no-permission");
            return true;
        }
        if (!plugin.settings().carryEnabled) {
            msg.send(carrier, "carry-disabled");
            return true;
        }
        if (!carrier.hasPermission("asuwiride.direct")) {
            msg.send(carrier, "direct-denied", "command", "/carry");
            return true;
        }

        final Player target = Players.find(args[0]);
        if (target == null) {
            msg.send(carrier, "player-not-found", "player", args[0]);
            return true;
        }

        MountActions.carry(plugin, carrier, target);
        return true;
    }

    // ------------------------------------------------------------------
    // 放下背上的人
    // ------------------------------------------------------------------

    private boolean drop(Player carrier) {
        final Messages msg = plugin.messages();
        final List<Player> passengers = plugin.rideService().playerPassengers(carrier);
        if (passengers.isEmpty()) {
            msg.send(carrier, "carry-none");
            return true;
        }
        for (Player passenger : passengers) {
            if (plugin.rideService().dismount(passenger)) {
                msg.send(passenger, "carry-drop-target", "player", carrier.getName());
                msg.send(carrier, "carry-drop", "player", passenger.getName());
            }
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        // 玩家名只补给有权限直接指定的人（普通玩家只能右键选择）
        if (args.length == 1) {
            final List<String> options = new ArrayList<>();
            if (sender.hasPermission("asuwiride.direct") || sender.hasPermission("asuwiride.admin")) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    options.add(online.getName());
                }
            }
            if (sender.hasPermission("asuwiride.toggle")) {
                options.add("toggle");
            }
            final String lower = args[0].toLowerCase(Locale.ROOT);
            options.removeIf(name -> !name.toLowerCase(Locale.ROOT).startsWith(lower));
            Collections.sort(options);
            return options;
        }
        return Collections.emptyList();
    }
}
