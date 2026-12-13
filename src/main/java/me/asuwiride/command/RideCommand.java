package me.asuwiride.command;

import me.asuwiride.ClickSelectService;
import me.asuwiride.Messages;
import me.asuwiride.AsuwiRidePlugin;
import me.asuwiride.RideService.MountResult;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * /ride 命令。
 *
 * <p>子命令：{@code <玩家>}、{@code toggle}、{@code list}、{@code reload}、{@code help}。</p>
 *
 * <p>不带参数时：
 * <ul>
 *   <li>正在骑 → 下来；</li>
 *   <li>没在骑 → 进入“右键选择”模式，右键一个玩家就骑上去；再输一次取消。</li>
 * </ul></p>
 */
public final class RideCommand implements TabExecutor {

    private final AsuwiRidePlugin plugin;

    public RideCommand(AsuwiRidePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            return handleEmpty(sender);
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help", "?" -> {
                return help(sender);
            }
            case "toggle" -> {
                return toggle(sender, args);
            }
            case "list" -> {
                return list(sender);
            }
            case "reload" -> {
                return reload(sender);
            }
            case "cleanup" -> {
                return cleanup(sender, args);
            }
            default -> {
                return ride(sender, args);
            }
        }
    }

    // ------------------------------------------------------------------
    // /ride —— 下车 / 进入右键选择模式
    // ------------------------------------------------------------------

    private boolean handleEmpty(CommandSender sender) {
        final Messages msg = plugin.messages();
        if (!(sender instanceof Player player)) {
            msg.send(sender, "player-only");
            return true;
        }
        if (!player.hasPermission("asuwiride.use")) {
            msg.send(player, "no-permission");
            return true;
        }

        if (plugin.rideService().isRidingPlayer(player)) {
            final boolean carried = plugin.rideService().isCarried(player);
            final Player vehicle = plugin.rideService().vehicleOf(player);
            if (plugin.rideService().dismount(player)) {
                msg.send(player, carried ? "carry-drop-target" : "dismount-success",
                        "player", vehicle == null ? "" : vehicle.getName());
                playSound(player, Sound.ENTITY_HORSE_SADDLE, 0.7F, 0.8F);
            } else {
                msg.send(player, "not-riding");
            }
            return true;
        }

        // 有人骑在自己身上：把他们放下来
        final java.util.List<Player> passengers = plugin.rideService().playerPassengers(player);
        if (!passengers.isEmpty()) {
            boolean dropped = false;
            for (Player passenger : passengers) {
                if (plugin.rideService().dismount(passenger)) {
                    dropped = true;
                    msg.send(passenger, "rider-eject-target", "player", player.getName());
                    msg.send(player, "rider-eject", "player", passenger.getName());
                }
            }
            if (dropped) {
                playSound(player, Sound.ENTITY_HORSE_SADDLE, 0.7F, 0.8F);
                return true;
            }
        }

        if (plugin.selection().active(player)) {
            plugin.selection().cancel(player);
            msg.send(player, "select-cancelled");
            return true;
        }

        plugin.selection().start(player, ClickSelectService.Mode.RIDE);
        msg.send(player, "select-ride", "seconds", plugin.settings().selectTimeoutSeconds);
        return true;
    }

    // ------------------------------------------------------------------
    // /ride <玩家>
    // ------------------------------------------------------------------

    private boolean ride(CommandSender sender, String[] args) {
        final Messages msg = plugin.messages();

        // 管理员：/ride <骑手> <被骑者>，强制某玩家骑到某玩家身上
        if (args.length >= 2) {
            if (!sender.hasPermission("asuwiride.admin")) {
                msg.send(sender, "no-permission");
                return true;
            }
            final Player targetRider = Players.find(args[0]);
            final Player vehicle = Players.find(args[1]);
            if (targetRider == null) {
                msg.send(sender, "player-not-found", "player", args[0]);
                return true;
            }
            if (vehicle == null) {
                msg.send(sender, "player-not-found", "player", args[1]);
                return true;
            }
            if (MountActions.ride(plugin, targetRider, vehicle) == MountResult.SUCCESS) {
                msg.send(sender, "admin-ride-success", "a", targetRider.getName(), "b", vehicle.getName());
            }
            return true;
        }

        if (!(sender instanceof Player rider)) {
            msg.send(sender, "player-only");
            return true;
        }
        if (!rider.hasPermission("asuwiride.use")) {
            msg.send(rider, "no-permission");
            return true;
        }
        if (!rider.hasPermission("asuwiride.direct")) {
            msg.send(rider, "direct-denied", "command", "/ride");
            return true;
        }

        final Player target = Players.find(args[0]);
        if (target == null) {
            msg.send(rider, "player-not-found", "player", args[0]);
            return true;
        }

        MountActions.ride(plugin, rider, target);
        return true;
    }

    // ------------------------------------------------------------------
    // /ride toggle [玩家]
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

        final boolean allowed = plugin.rideService().toggleAllowsRiding(target);
        if (other) {
            msg.send(sender, allowed ? "toggle-on-other" : "toggle-off-other", "player", target.getName());
        } else {
            msg.send(sender, allowed ? "toggle-on" : "toggle-off");
        }
        return true;
    }

    // ------------------------------------------------------------------
    // /ride list
    // ------------------------------------------------------------------

    private boolean list(CommandSender sender) {
        final Messages msg = plugin.messages();
        if (!sender.hasPermission("asuwiride.list")) {
            msg.send(sender, "no-permission");
            return true;
        }

        final List<String> lines = new ArrayList<>();
        for (Player online : Bukkit.getOnlinePlayers()) {
            final Player vehicle = plugin.rideService().vehicleOf(online);
            if (vehicle == null) {
                continue;
            }
            if (plugin.rideService().isCarried(online)) {
                lines.add(msg.get("list-entry-carry", "carrier", vehicle.getName(), "passenger", online.getName()));
            } else {
                lines.add(msg.get("list-entry", "rider", online.getName(), "vehicle", vehicle.getName()));
            }
        }

        if (lines.isEmpty()) {
            msg.send(sender, "list-empty");
            return true;
        }
        sender.sendMessage(msg.prefix() + msg.get("list-header", "count", lines.size()));
        for (String line : lines) {
            sender.sendMessage(line);
        }
        return true;
    }

    // ------------------------------------------------------------------
    // /ride reload
    // ------------------------------------------------------------------

    private boolean reload(CommandSender sender) {
        if (!sender.hasPermission("asuwiride.reload")) {
            plugin.messages().send(sender, "no-permission");
            return true;
        }
        plugin.reloadPlugin();
        plugin.messages().send(sender, "reload-success",
                "limit", plugin.settings().maxStack,
                "cooldown", plugin.settings().cooldownSeconds);
        return true;
    }

    // ------------------------------------------------------------------
    // 工具
    // ------------------------------------------------------------------

    /** /ride cleanup [frogs] —— 清掉残留座椅实体；加 frogs 时连“蝌蚪变的青蛙”一起清。 */
    private boolean cleanup(CommandSender sender, String[] args) {
        if (!sender.hasPermission("asuwiride.reload")) {
            plugin.messages().send(sender, "no-permission");
            return true;
        }
        int removed = plugin.seatService().purgeLeftovers();
        if (args.length >= 2 && args[1].equalsIgnoreCase("frogs")) {
            removed += plugin.seatService().purgeFrogs();
        }
        plugin.messages().send(sender, "cleanup-done", "count", removed);
        return true;
    }

    private boolean help(CommandSender sender) {
        final Messages msg = plugin.messages();
        for (int i = 1; i <= 9; i++) {
            sender.sendMessage(msg.get("help-" + i));
        }
        return true;
    }

    private void playSound(Player player, Sound sound, float volume, float pitch) {
        if (!plugin.settings().playSounds) {
            return;
        }
        try {
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (RuntimeException ignored) {
            // 不同服务端版本的音效注册表可能变化，放不出声音不影响功能
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            final List<String> options = new ArrayList<>();
            // 玩家名只补给有权限直接指定的人（普通玩家只能右键选择）
            if (sender.hasPermission("asuwiride.direct") || sender.hasPermission("asuwiride.admin")) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    options.add(online.getName());
                }
            }
            options.add("toggle");
            options.add("help");
            if (sender.hasPermission("asuwiride.list")) {
                options.add("list");
            }
            if (sender.hasPermission("asuwiride.reload")) {
                options.add("reload");
                options.add("cleanup");
            }
            return filter(options, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("toggle")) {
            if (!sender.hasPermission("asuwiride.admin")) {
                return Collections.emptyList();
            }
            final List<String> names = new ArrayList<>();
            for (Player online : Bukkit.getOnlinePlayers()) {
                names.add(online.getName());
            }
            return filter(names, args[1]);
        }
        return Collections.emptyList();
    }

    private static List<String> filter(List<String> options, String prefix) {
        final String lower = prefix.toLowerCase(Locale.ROOT);
        final List<String> result = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(lower)) {
                result.add(option);
            }
        }
        Collections.sort(result);
        return result;
    }
}
